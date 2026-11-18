package com.pig4cloud.pig.admin.api.vo;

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
public class ActionVO implements Serializable {
    /**
     * 动作ID
     * 
     */
    private Long actionId;

    /**
     * 动作名称
     * 
     */
    private String actionName;

    /**
     * 动作标识
     */
    private String actionKey;
}
