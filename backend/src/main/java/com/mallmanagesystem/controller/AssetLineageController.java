package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.dto.AssetLineageVO;
import com.mallmanagesystem.service.IAssetLineageService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/asset/lineage")
@RequiredArgsConstructor
public class AssetLineageController {

    private final IAssetLineageService lineageService;

    @GetMapping("/{assetType}/{assetId}/tree")
    @PreAuthorize("hasAuthority('asset:lineage:view')")
    public Result<AssetLineageVO> getTree(@PathVariable String assetType, @PathVariable Long assetId) {
        return Result.success(lineageService.getLineageTree(assetType, assetId));
    }
}
