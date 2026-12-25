package com.pig4cloud.pig.admin.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pig4cloud.pig.admin.api.dto.PermissionDTO;
import com.pig4cloud.pig.admin.api.entity.SysPermission;
import com.pig4cloud.pig.admin.api.vo.PermissionVO;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SysPermissionMapper extends BaseMapper<SysPermission> {

	List<SysPermission> listPermissionsByRoleIds(List<Long> roleIds);

	@Select("SELECT COUNT(*) FROM sys_permission WHERE perm_code = #{permCode}")
	long countByPermCode(@Param("permCode") String permCode);

	@Select("SELECT DISTINCT p.* FROM sys_permission p " +
            "INNER JOIN sys_role_permission rp ON p.permission_id = rp.permission_id " +
            "INNER JOIN sys_user_role ur ON rp.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<SysPermission> listByUserId(@Param("userId") Long userId);
    PermissionVO queryPermissionVOById(@Param("id") Long id);
    IPage<PermissionVO> selectPermissionVOPage(Page<?> page, @Param("ew") Wrapper<SysPermission> wrapper);
    List<PermissionDTO> listAuthorizeRules();

}