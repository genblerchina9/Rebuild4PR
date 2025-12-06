package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.*;

/**
 * 角色更新请求DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-10-26
 */
@Data
public class RoleUpdateRequest {

    /**
     * 角色ID
     */
    @NotNull(message = "角色ID不能为空")
    @Positive(message = "角色ID必须为正数")
    private Long id;

    /**
     * 角色名称
     */
    @NotBlank(message = "角色名称不能为空")
    @Size(min = 2, max = 20, message = "角色名称长度必须在2-20个字符之间")
    @Pattern(regexp = "^[\u4e00-\u9fa5a-zA-Z0-9_]+$", message = "角色名称只能包含中文、字母、数字和下划线")
    private String roleName;

    /**
     * 角色权限字符串
     */
    @NotBlank(message = "角色权限字符串不能为空")
    @Size(min = 2, max = 100, message = "角色权限字符串长度必须在2-100个字符之间")
    @Pattern(regexp = "^[a-zA-Z0-9_:]+$", message = "角色权限字符串只能包含字母、数字、下划线和冒号")
    private String roleKey;

    /**
     * 显示顺序
     */
    @NotNull(message = "显示顺序不能为空")
    @Min(value = 0, message = "显示顺序不能小于0")
    @Max(value = 999, message = "显示顺序不能大于999")
    private Integer roleSort;

    /**
     * 数据范围（1：全部数据权限 2：自定义数据权限 3：本部门数据权限 4：本部门及以下数据权限）
     */
    @NotNull(message = "数据范围不能为空")
    @Min(value = 1, message = "数据范围值不正确")
    @Max(value = 4, message = "数据范围值不正确")
    private Integer dataScope;

    /**
     * 菜单树选择项是否关联显示（ 0：父子不互相关联显示 1：父子互相关联显示）
     */
    @NotNull(message = "菜单树选择项不能为空")
    @Min(value = 0, message = "菜单树选择项值不正确")
    @Max(value = 1, message = "菜单树选择项值不正确")
    private Integer menuCheckStrictly;

    /**
     * 部门树选择项是否关联显示（0：父子不互相关联显示 1：父子互相关联显示）
     */
    @NotNull(message = "部门树选择项不能为空")
    @Min(value = 0, message = "部门树选择项值不正确")
    @Max(value = 1, message = "部门树选择项值不正确")
    private Integer deptCheckStrictly;

    /**
     * 角色状态（0：停用 1：正常）
     */
    @NotNull(message = "角色状态不能为空")
    @Min(value = 0, message = "角色状态值不正确")
    @Max(value = 1, message = "角色状态值不正确")
    private Integer status;

    /**
     * 备注
     */
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    /**
     * 菜单ID列表
     */
    @NotEmpty(message = "至少选择一个菜单权限")
    private Long[] menuIds;

    /**
     * 部门ID列表（自定义数据权限时使用）
     */
    private Long[] deptIds;
}