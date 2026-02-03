package com.mallmanagesystem.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 资产位置批量更新DTO
 *
 * @author system
 * @version 1.0.0
 * @since 2025-01-21
 */
@Data
public class AssetPositionUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 位置更新列表
     */
    private List<PositionItem> positions;

    /**
     * 位置更新项
     */
    @Data
    public static class PositionItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 资产ID（接收字符串类型避免JavaScript精度丢失）
         */
        private String id;

        /**
         * 资产类型
         */
        private String assetType;

        /**
         * 位置信息
         */
        private AssetVisualDTO.Position position;

        /**
         * 获取ID的Long值
         */
        public Long getIdAsLong() {
            if (id == null || id.isEmpty()) {
                return null;
            }
            try {
                return Long.parseLong(id);
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
