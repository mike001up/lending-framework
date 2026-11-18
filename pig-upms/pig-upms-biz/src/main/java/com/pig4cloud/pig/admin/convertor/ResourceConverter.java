package com.pig4cloud.pig.admin.convertor;

import com.pig4cloud.pig.admin.api.dto.SysResourceDTO;
import com.pig4cloud.pig.admin.api.entity.SysResource;
import com.pig4cloud.pig.admin.api.vo.ResourceVO;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResourceConverter {    
    ResourceVO toVo(SysResource resource);
    SysResource toEntity(SysResourceDTO userDTO);
    
}
