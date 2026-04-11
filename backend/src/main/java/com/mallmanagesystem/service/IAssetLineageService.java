package com.mallmanagesystem.service;

import com.mallmanagesystem.dto.AssetLineageVO;

public interface IAssetLineageService {

    AssetLineageVO getLineageTree(String assetType, Long assetId);
}
