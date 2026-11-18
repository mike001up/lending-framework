package com.pig4cloud.pig.admin.convertor;

import com.pig4cloud.pig.admin.api.dto.ActionDTO;
import com.pig4cloud.pig.admin.api.entity.SysAction;
import com.pig4cloud.pig.admin.api.vo.ActionVO;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ActionConverter {    
    ActionVO toVo(SysAction resource);
    SysAction toEntity(ActionDTO userDTO);
    
}
