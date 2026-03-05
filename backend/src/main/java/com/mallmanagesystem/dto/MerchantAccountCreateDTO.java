package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 商户账号创建DTO
 */
@Data
public class MerchantAccountCreateDTO {

    /** 商户ID */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /** 手机号（用作登录用户名） */
    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的手机号码")
    private String phone;

    /** 姓名 */
    @NotBlank(message = "姓名不能为空")
    @Size(min = 2, max = 10, message = "姓名长度2-10个字符")
    private String realname;

    /** 备注 */
    private String remark;
}
