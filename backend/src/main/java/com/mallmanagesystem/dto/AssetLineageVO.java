package com.mallmanagesystem.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
public class AssetLineageVO {

    private Long assetId;
    private String assetType;
    private String assetCode;
    private String assetName;
    private String status;
    private String changeType;
    private LocalDate effectiveDate;
    private Long orderId;
    private String orderNo;

    private List<AssetLineageVO> parents = new ArrayList<AssetLineageVO>();

    private List<AssetLineageVO> children = new ArrayList<AssetLineageVO>();
}
