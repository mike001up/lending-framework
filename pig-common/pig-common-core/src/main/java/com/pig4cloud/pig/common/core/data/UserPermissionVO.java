package com.pig4cloud.pig.common.core.data;

import lombok.Data;
import java.io.Serializable;
import java.util.Map;
import java.util.Set;

@Data
public class UserPermissionVO implements Serializable {
    // 前端按钮标识
    private Set<String> buttons;  

    // 后端权限码    
    private Set<String> codes; 
      
    // 数据权限表名 -> 范围配置     
    private Map<String, DataScopeConfig> dataScopes; 
}
