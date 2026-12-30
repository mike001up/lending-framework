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
    // @Select("<script>" +
    //     "SELECT DISTINCT p.permission_id, p.permission_code, p.api_configs " +
    //     "FROM sys_role r " +
    //     "JOIN sys_role_permission rp ON r.role_id = rp.role_id " +
    //     "JOIN sys_permission p ON rp.permission_id = p.permission_id " +
    //     "WHERE r.role_code IN " +
    //     "<foreach collection='roleCodes' item='code' open='(' separator=',' close=')'>#{code}</foreach> " +
    //     "AND r.is_del = 'NO' AND p.is_del = 'NO' AND p.api_configs IS NOT NULL" +
    //     "</script>")
    // List<SysPermission> selectPermissionsByRoleCodes(@Param("roleCodes") List<String> roleCodes);
    /**
     * 按角色 code 列表查权限点（含 api_configs / button_codes / data_scope）
     */
    List<SysPermission> selectPermissionsByRoleCodes(@Param("roleCodes") List<String> roleCodes);

}