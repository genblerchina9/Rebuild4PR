package com.mallmanagesystem.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class AssetMergeOrderDTO {

    private Long id;

    @NotBlank(message = "资产类型不能为空")
    private String sourceAssetType;

    @NotNull(message = "源资产ID列表不能为空")
    @Size(min = 2, message = "至少选择2个资产合并")
    private List<Long> sourceAssetIds;

    private Integer isAdjacent;

    @NotBlank(message = "新编码不能为空")
    private String targetCode;

    private String targetName;

    @NotNull(message = "合并后面积不能为空")
    private BigDecimal targetArea;

    private String targetPosition;

    @NotNull(message = "生效日期不能为空")
    private LocalDate effectiveDate;

    private String reason;

    @NotNull(message = "建筑ID不能为空")
    private Long buildingId;

    @NotNull(message = "楼层ID不能为空")
    private Long floorId;

    private String sourceSnapshot;
}
