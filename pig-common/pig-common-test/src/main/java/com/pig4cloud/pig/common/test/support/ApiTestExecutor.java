package com.pig4cloud.pig.common.test.support;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers; // 🔥 新增引入

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ApiTestExecutor {

    private final WebTestClient webTestClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    

    public ApiTestExecutor(String baseUrl) {
        this.webTestClient = WebTestClient.bindToServer()
                .baseUrl(baseUrl)
                .responseTimeout(Duration.ofSeconds(15))
                .build();
    }

    public RequestBuilder request(HttpMethod method, String uri) {
        return new RequestBuilder(webTestClient, method, uri, objectMapper);
    }

    public static class RequestBuilder {
        private final WebTestClient webTestClient;
        private final HttpMethod method;
        private final String uri;
        private final ObjectMapper objectMapper;
        
        private final Map<String, String> headers = new java.util.HashMap<>();
        private MultiValueMap<String, String> queryParams = new LinkedMultiValueMap<>();
        
        private Object bodyObject;
        private MediaType contentType;
        
        private int concurrentCount = 1;
        // 在 RequestBuilder 类中新增变量
        private java.util.function.Function<Integer, Map<String, String>> dynamicHeaders;

        public RequestBuilder(WebTestClient webTestClient, HttpMethod method, String uri, ObjectMapper mapper) {
            this.webTestClient = webTestClient;
            this.method = method;
            this.uri = uri;
            this.objectMapper = mapper;
        }

        // 新增方法
        public RequestBuilder dynamicHeaders(java.util.function.Function<Integer, Map<String, String>> dynamicHeaders) {
            this.dynamicHeaders = dynamicHeaders;
            return this;
        }
        public RequestBuilder header(String key, String value) {
            this.headers.put(key, value);
            return this;
        }

        public RequestBuilder queryParam(String key, String... values) {
            for (String val : values) this.queryParams.add(key, val);
            return this;
        }

        public RequestBuilder jsonBody(Object dto) {
            this.bodyObject = dto;
            this.contentType = MediaType.APPLICATION_JSON;
            return this;
        }

        public RequestBuilder formBody(Object dto) {
            this.bodyObject = dto;
            this.contentType = MediaType.APPLICATION_FORM_URLENCODED;
            return this;
        }

        public RequestBuilder concurrency(int count) {
            this.concurrentCount = count;
            return this;
        }

        public ApiResponse execute() {
            List<EntityExchangeResult<String>> results = Flux.range(1, concurrentCount)
                    .flatMap(i -> {
                        WebTestClient.RequestBodySpec spec = webTestClient.method(method)
                                .uri(uriBuilder -> uriBuilder.path(uri).queryParams(queryParams).build());

                        headers.forEach(spec::header);
                        // 2. 🔥 设置动态 Headers（如果有）
                        if (dynamicHeaders != null) {
                            Map<String, String> dynamic = dynamicHeaders.apply(i);
                            if (dynamic != null) {
                                dynamic.forEach(spec::header);
                            }
                        }
                        if (bodyObject != null && contentType != null) {
                            spec.contentType(contentType);
                            if (contentType.equals(MediaType.APPLICATION_JSON)) {
                                spec.bodyValue(bodyObject);
                            } else if (contentType.equals(MediaType.APPLICATION_FORM_URLENCODED)) {
                                Map<String, Object> map = objectMapper.convertValue(bodyObject, new TypeReference<Map<String, Object>>() {});
                                MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
                                map.forEach((k, v) -> {
                                    if (v != null) formData.add(k, String.valueOf(v));
                                });
                                spec.body(BodyInserters.fromFormData(formData));
                            }
                        }

                        // 🔥 修复点：使用 expectBody 获取 EntityExchangeResult，并加入弹性线程池支持并发
                        return Mono.fromCallable(() -> spec.exchange()
                                .expectBody(String.class)
                                .returnResult())
                                .subscribeOn(Schedulers.boundedElastic());
                    })
                    .collectList()
                    .block();

            return new ApiResponse(results, objectMapper);
        }
    }

    public static class ApiResponse {
        private final List<EntityExchangeResult<String>> results;
        private final ObjectMapper objectMapper;

        public ApiResponse(List<EntityExchangeResult<String>> results, ObjectMapper objectMapper) {
            this.results = results;
            this.objectMapper = objectMapper;
        }

        public ApiResponse assertAllStatusOk() {
            for (EntityExchangeResult<String> res : results) {
                if (res.getStatus() != HttpStatus.OK) {
                    throw new AssertionError("期望所有请求 200 OK，但发现: " + res.getStatus() + "，Body: " + res.getResponseBody());
                }
            }
            return this;
        }

        public ApiResponse assertStatusCount(HttpStatus status, long expectedCount) {
            long actual = results.stream().filter(r -> r.getStatus() == status).count();
            if (actual != expectedCount) {
                throw new AssertionError(String.format("期望状态码 %s 的数量为 %d，实际为 %d", status.value(), expectedCount, actual));
            }
            return this;
        }

        public ApiResponse assertRateLimited() {
            if (results.stream().noneMatch(r -> r.getStatus() == HttpStatus.TOO_MANY_REQUESTS)) {
                throw new AssertionError("期望触发限流(429)，但实际没有被拦截的请求！");
            }
            return this;
        }

        public String getFirstSuccessBody() {
            return results.stream()
                    .filter(r -> r.getStatus().is2xxSuccessful())
                    .findFirst()
                    .map(EntityExchangeResult::getResponseBody)
                    .orElseThrow(() -> new AssertionError("没有成功的响应可以提取 Body"));
        }

        public <T> T getFirstSuccessAs(Class<T> clazz) {
            try {
                return objectMapper.readValue(getFirstSuccessBody(), clazz);
            } catch (Exception e) {
                throw new RuntimeException("反序列化失败: " + getFirstSuccessBody(), e);
            }
        }

        public <T> T getFirstSuccessAs(TypeReference<T> typeRef) {
            try {
                return objectMapper.readValue(getFirstSuccessBody(), typeRef);
            } catch (Exception e) {
                throw new RuntimeException("泛型反序列化失败: " + getFirstSuccessBody(), e);
            }
        }

        public ApiResponse assertAllSuccessBodies(Consumer<JsonNode> assertion) {
            List<EntityExchangeResult<String>> successResults = results.stream()
                    .filter(r -> r.getStatus().is2xxSuccessful())
                    .toList();

            if (successResults.isEmpty()) {
                throw new AssertionError("没有成功的响应可以进行 Body 断言");
            }

            for (EntityExchangeResult<String> res : successResults) {
                try {
                    JsonNode json = objectMapper.readTree(res.getResponseBody());
                    assertion.accept(json);
                } catch (Exception e) {
                    throw new AssertionError("JSON 断言失败: " + res.getResponseBody(), e);
                }
            }
            return this;
        }

        public ApiResponse printSummary() {
            System.out.println("====== 📊 API 测试结果统计 ======");
            System.out.println("总请求数: " + results.size());
            long success = results.stream().filter(r -> r.getStatus().is2xxSuccessful()).count();
            System.out.println("成功 (2xx): " + success);
            long limited = results.stream().filter(r -> r.getStatus() == HttpStatus.TOO_MANY_REQUESTS).count();
            System.out.println("限流 (429): " + limited);
            System.out.println("其他异常: " + (results.size() - success - limited));
            System.out.println("==============================");
            return this;
        }
    }
}