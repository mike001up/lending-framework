package com.pig4cloud.pig.common.core.constant.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 数据范围类型
 */
@Getter
@RequiredArgsConstructor
public enum DataScopeTypeEnum {
	/** 全部数据 */
	ALL,
	/** 仅本人数据 */
	SELF,
	/** 本人及子节点数据 */
	SELF_AND_CHILD,
	/** 自定义数据 */
	CUSTOM;
}