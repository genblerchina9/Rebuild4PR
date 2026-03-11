package com.mallmanagesystem.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商户关联的单个账号信息
 */
@Data
public class AccountItemVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String username;

    private String realname;

    private String phone;

    /** 状态: 0停用 1正常 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime loginDate;

    /** 用户类型: STAFF/MERCHANT */
    private String userType;

    /** 是否已绑定微信 */
    private Boolean wxBound;

    /** 微信昵称 */
    private String wxNickname;

    /** 微信头像URL */
    private String wxAvatar;
}
