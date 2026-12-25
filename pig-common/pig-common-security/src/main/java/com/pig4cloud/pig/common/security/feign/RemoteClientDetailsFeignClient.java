package com.pig4cloud.pig.common.security.feign;

import com.pig4cloud.pig.common.core.constant.ServiceNameConstants;
import com.pig4cloud.pig.common.core.util.R;
import com.pig4cloud.pig.common.security.dto.ClientRegisteredDTO;
import com.pig4cloud.pig.common.security.service.ClientDetailsService;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 默认的 ClientDetailsService Feign 实现
 */
@FeignClient(contextId = "remoteClientDetailsFeignClient", value = ServiceNameConstants.UPMS_SERVICE)
public interface RemoteClientDetailsFeignClient extends ClientDetailsService {


    /**
     * @InternalFeign 这个远程调用，不能加入 服务间调用验证
     * 原因如下：
     * 
     * 1，fein 会被 PigFeignInnerRequestInterceptor 切面内部调用服务验证 /auth/oauth2/token
     * 
     * 2，服务间认证调用-->调用此接口
     * 
     * 由此形成了调用循环
     * 
     */
    @GetMapping("/client/details")
    R<ClientRegisteredDTO> loadClientByClientId(@RequestParam("clientId") String clientId);
}
