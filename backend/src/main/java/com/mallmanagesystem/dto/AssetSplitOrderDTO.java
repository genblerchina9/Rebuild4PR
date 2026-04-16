package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class AssetSplitOrderDTO {

    private Long id;

    @NotBlank(message = "资产类型不能为空")
    private String sourceAssetType;

    @NotNull(message = "原资产ID不能为空")
    private Long sourceAssetId;

    @NotNull(message = "生效日期不能为空")
    private LocalDate effectiveDate;

    private String splitMethod;

    private String reason;

    @NotNull(message = "建筑ID不能为空")
    private Long buildingId;

    @NotNull(message = "楼层ID不能为空")
    private Long floorId;

    private String sourceSnapshot;

    @NotNull(message = "拆分明细不能为空")
    @Size(min = 2, message = "至少拆分为2个资产")
    private List<SplitItem> items;

    @Data
    public static class SplitItem {
        @NotBlank(message = "新编码不能为空")
        private String newCode;
        private String newName;
        @NotNull(message = "新面积不能为空")
        private BigDecimal newArea;
        private BigDecimal newRentableArea;
        private String newPosition;
        private Integer sortOrder;
    }
}
