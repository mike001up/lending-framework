/*
 * Copyright (c) 2020 pig4cloud Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.pig4cloud.pig.common.core.constant;

/**
 * @author lengleng
 * @date 2019/2/1
 */
public interface CommonConstants {

	/**
	 * 删除
	 */
	String STATUS_DEL = "1";

	/**
	 * 正常
	 */
	String STATUS_NORMAL = "0";

	/**
	 * 锁定
	 */
	String STATUS_LOCK = "9";

	/**
	 * 菜单树根节点
	 */
	Long MENU_TREE_ROOT_ID = -1L;

	/**
	 * 菜单
	 */
	String MENU = "0";

	/**
	 * 编码
	 */
	String UTF8 = "UTF-8";

	/**
	 * JSON 资源
	 */
	String CONTENT_TYPE = "application/json; charset=utf-8";

	/**
	 * 前端工程名
	 */
	String FRONT_END_PROJECT = "pig-ui";

	/**
	 * 后端工程名
	 */
	String BACK_END_PROJECT = "pig";

	/**
	 * 成功标记
	 */
	Integer SUCCESS = 0;

	/**
	 * 失败标记
	 */
	Integer FAIL = 1;

	/**
	 * 当前页
	 */
	String CURRENT = "current";

	/**
	 * size
	 */
	String SIZE = "size";

	/**
	 * 请求开始时间
	 */
	String REQUEST_START_TIME = "REQUEST-START-TIME";
	// /**
	//  * 网关转发的用户请求client
	//  */
	// String GATEWAY_CLIENT_ATTR = "gateway_client_id";

	/**
	 * 请求头 语言传参
	 */
	String ACCEPT_LANGUAGE = "Accept-Language";

	/**
	 * 商户角色
	 */
	String MERCHANT = "MERCHANT";
	/**
	 * 用户类型 SYSTEM 后台用户，FRONTEND APP用户，MERCHANT 商户
	 */
	String SYSTEM = "SYSTEM";
	/**
	 * APP用户
	 */
	String FRONTEND = "FRONTEND";
	/**
	 * 请求头传参对象
	 */
	// String CLIENT = "x-client_id";
	/**
	 * 后台
	 */
	String BMS = "bms";
	/**
	 * 前台
	 */
	String APP = "app";
	/**
	 * 用户被注销或禁止登录
	 */
	String USER_BLOCKED = "user_blocked";
	/**
	 * 用户不存在
	 */
	String USER_NOT_EXIST = "user_not_exist";
	/**
	 * 调试信息的识别前缀 
	 * {}  一般是请求 ID
	 */
	String DEBUG_PREFIX = "request_{}_";

    // Long ACCOUNT_LOCKOUT_DURATION_MINUTES = 1L;

}
