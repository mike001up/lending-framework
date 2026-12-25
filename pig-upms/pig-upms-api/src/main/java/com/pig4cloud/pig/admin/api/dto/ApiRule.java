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
    private String path;
    private String method;
    private String permissionCode;
}
