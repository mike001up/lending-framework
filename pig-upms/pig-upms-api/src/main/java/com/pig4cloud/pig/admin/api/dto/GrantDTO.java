package com.pig4cloud.pig.admin.api.dto;

import java.util.List;

import lombok.Data;

@Data
public class GrantDTO {
    private List<Long> permissionIds;
}
