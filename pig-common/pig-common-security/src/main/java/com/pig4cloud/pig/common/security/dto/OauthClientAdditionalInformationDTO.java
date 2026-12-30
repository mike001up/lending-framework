package com.pig4cloud.pig.common.security.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Data;

@Data
public class OauthClientAdditionalInformationDTO {
	private  Integer encFlag;

	private Integer captchaFlag;

	private Integer onlineQuantity;

	private String ipAction;
}
