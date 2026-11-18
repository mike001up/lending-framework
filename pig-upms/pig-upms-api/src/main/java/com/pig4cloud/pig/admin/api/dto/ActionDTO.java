package com.pig4cloud.pig.admin.api.dto;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 
 * 动作表
 * 
 */
@Data
public class ActionDTO implements Serializable {
    @Schema(description = "动作ID")
    private Long actionId;

    @NotBlank(message = "动作名称不能为空")
    @Schema(description = "动作名称")
    private String actionName;

    @NotBlank(message = "动作标识不能为空")
    @Schema(description = "动作标识")
    private String actionKey;
}
