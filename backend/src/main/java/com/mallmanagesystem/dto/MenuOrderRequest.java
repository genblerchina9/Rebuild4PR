package com.mallmanagesystem.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜单排序更新请求DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MenuOrderRequest {
    private Long id;
    private Long parentId;
    private Integer orderNum;
}
