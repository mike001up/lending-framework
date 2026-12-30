package com.pig4cloud.pig.common.security.service;

import com.pig4cloud.pig.common.core.annotation.InternalFeign;
import com.pig4cloud.pig.common.core.constant.SecurityConstants;
import com.pig4cloud.pig.common.core.constant.ServiceNameConstants;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(contextId = "remoteServiceAuthClient", value = ServiceNameConstants.UPMS_SERVICE)
public interface RemoteServiceAuthClient {

	/**
	 * 这个远程调用不能被标记为内部方法，否则会进入循环依赖
	 * 警告:
	 * 需要将 此 api 加入网关的黑名单，防止从外部调用
	 * @param callerServiceId
	 * @param providerServiceId
	 * @param requestPath
	 * @param method
	 * @return
	 */
	@GetMapping("/client/serviceAuth/check")
	Boolean checkServiceAuth(@RequestParam("callerServiceId") String callerServiceId,
			@RequestParam("providerServiceId") String providerServiceId,
			@RequestParam("requestPath") String requestPath,
			@RequestParam("method") String method);

}
