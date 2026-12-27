package com.pig4cloud.pig.admin.convertor;

import com.pig4cloud.pig.admin.api.dto.SysOauthClientDTO;
import com.pig4cloud.pig.admin.api.entity.SysOauthClientAdditionalInformation;
import com.pig4cloud.pig.admin.api.entity.SysOauthClientDetails;
import com.pig4cloud.pig.admin.api.vo.SysOauthClientVO;
import com.pig4cloud.pig.common.security.dto.ClientRegisteredDTO;
import com.pig4cloud.pig.common.security.dto.OauthClientAdditionalInformationDTO;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface ClientConverter {    
    SysOauthClientVO toVo(SysOauthClientDetails client);
    SysOauthClientDetails toEntity(SysOauthClientDTO clientDto);
    @Mapping(source = "scope", target = "scopes")
    @Mapping(source = "webServerRedirectUri", target = "redirectUris")
    @Mapping(source = "additionalInformation", target = "additionalInformation",
             qualifiedByName = "toAdditionalInfoDTO")
    ClientRegisteredDTO toClientRegisteredDTO(SysOauthClientDetails client);

    @Named("toAdditionalInfoDTO")
    default OauthClientAdditionalInformationDTO toAdditionalInfoDTO(SysOauthClientAdditionalInformation info) {
        if (info == null) {
            return null;
        }
        OauthClientAdditionalInformationDTO dto = new OauthClientAdditionalInformationDTO();
        dto.setEncFlag(info.getEncFlag());
        dto.setCaptchaFlag(info.getCaptchaFlag());
        dto.setOnlineQuantity(info.getOnlineQuantity());
        dto.setIpAction(info.getIpAction());
        return dto;
    }
}
