package com.pig4cloud.pig.admin.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiRule implements Serializable {
    /**
     * api 路径
     * eg. /users/details
     */
    private String path;
    /**
     * http 方法
     * GET POST PUT DELETE
     */
    private String method;
    /**
     * 这个属性不保存到数据库中，只是实体类中保留一边方便调用
     */
    private String permissionCode;
    /**
     * api 服务提供者
     * 一般是 client id
     */
    private String provider;
}
