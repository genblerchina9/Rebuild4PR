package com.mallmanagesystem.security;

import lombok.Data;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * 登录用户信息
 *
 * @author system
 * @version 1.0.0
 */
@Data
public class LoginUser implements UserDetails {

    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 部门ID
     */
    private Long deptId;

    /**
     * 部门名称
     */
    private String deptName;

    /**
     * 组织ID（登录时选择的组织）
     */
    private Long orgId;

    /**
     * 组织编码
     */
    private String orgCode;

    /**
     * 组织名称
     */
    private String orgName;

    /**
     * 组织层级
     */
    private Integer orgLevel;

    /**
     * 组织路径
     */
    private String orgPath;

    /**
     * 数据范围提示值（"1"=全部 "2"=自定义 "3"=本部门 "4"=本部门及子部门 "5"=仅本人）
     * 仅作缓存参考，实际以DB实时查询为准
     */
    private String dataScope;

    /**
     * 权限列表
     */
    private List<? extends GrantedAuthority> authorities;

    public LoginUser() {
    }

    public LoginUser(Long userId, String username, List<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.username = username;
        this.authorities = authorities;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return null;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
