package com.pig4cloud.pig.admin.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Map;
import java.util.Set;

import com.pig4cloud.pig.common.core.data.DataScopeConfig;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserPermissionVO implements Serializable {
    // 前端按钮标识
    private Set<String> buttons;  

    // 后端权限码    
    private Set<String> codes; 
      
    // 数据权限表名 -> 范围配置     
    private Map<String, DataScopeConfig> dataScopes; 
}
