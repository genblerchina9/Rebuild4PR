package com.mallmanagesystem.service.impl;

import com.mallmanagesystem.dto.AssetLineageVO;
import com.mallmanagesystem.entity.AssetLineage;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.entity.AssetSharedSpace;
import com.mallmanagesystem.entity.AssetWarehouse;
import com.mallmanagesystem.mapper.AssetLineageMapper;
import com.mallmanagesystem.mapper.AssetShopMapper;
import com.mallmanagesystem.mapper.AssetSharedSpaceMapper;
import com.mallmanagesystem.mapper.AssetWarehouseMapper;
import com.mallmanagesystem.service.IAssetLineageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssetLineageServiceImpl implements IAssetLineageService {

    private final AssetLineageMapper lineageMapper;
    private final AssetShopMapper assetShopMapper;
    private final AssetSharedSpaceMapper sharedSpaceMapper;
    private final AssetWarehouseMapper warehouseMapper;

    private static final int MAX_DEPTH = 10;

    @Override
    public AssetLineageVO getLineageTree(String assetType, Long assetId) {
        AssetLineageVO root = buildNode(assetType, assetId);
        if (root == null) {
            return null;
        }

        Set<Long> visited = new HashSet<Long>();
        visited.add(assetId);

        buildParents(root, assetType, assetId, visited, 0);
        buildChildren(root, assetType, assetId, visited, 0);

        return root;
    }

    private void buildParents(AssetLineageVO node, String assetType, Long assetId, Set<Long> visited, int depth) {
        if (depth >= MAX_DEPTH) {
            return;
        }
        List<AssetLineage> parentLinks = lineageMapper.selectParents(assetType, assetId);
        for (AssetLineage link : parentLinks) {
            if (visited.contains(link.getParentAssetId())) {
                continue;
            }
            visited.add(link.getParentAssetId());

            AssetLineageVO parentNode = buildNode(assetType, link.getParentAssetId());
            if (parentNode != null) {
                parentNode.setChangeType(link.getChangeType());
                parentNode.setEffectiveDate(link.getEffectiveDate());
                parentNode.setOrderId(link.getOrderId());
                node.getParents().add(parentNode);
                buildParents(parentNode, assetType, link.getParentAssetId(), visited, depth + 1);
            }
        }
    }

    private void buildChildren(AssetLineageVO node, String assetType, Long assetId, Set<Long> visited, int depth) {
        if (depth >= MAX_DEPTH) {
            return;
        }
        List<AssetLineage> childLinks = lineageMapper.selectChildren(assetType, assetId);
        for (AssetLineage link : childLinks) {
            if (visited.contains(link.getChildAssetId())) {
                continue;
            }
            visited.add(link.getChildAssetId());

            AssetLineageVO childNode = buildNode(assetType, link.getChildAssetId());
            if (childNode != null) {
                childNode.setChangeType(link.getChangeType());
                childNode.setEffectiveDate(link.getEffectiveDate());
                childNode.setOrderId(link.getOrderId());
                node.getChildren().add(childNode);
                buildChildren(childNode, assetType, link.getChildAssetId(), visited, depth + 1);
            }
        }
    }

    private AssetLineageVO buildNode(String assetType, Long assetId) {
        AssetLineageVO vo = new AssetLineageVO();
        vo.setAssetId(assetId);
        vo.setAssetType(assetType);

        switch (assetType) {
            case "SHOP": {
                AssetShop shop = assetShopMapper.selectById(assetId);
                if (shop != null) {
                    vo.setAssetCode(shop.getShopCode());
                    vo.setAssetName(shop.getShopName());
                    vo.setStatus(shop.getStatus());
                }
                break;
            }
            case "SHARED_SPACE": {
                AssetSharedSpace space = sharedSpaceMapper.selectById(assetId);
                if (space != null) {
                    vo.setAssetCode(space.getSpaceCode());
                    vo.setAssetName(space.getSpaceName());
                    vo.setStatus(space.getStatus());
                }
                break;
            }
            case "WAREHOUSE": {
                AssetWarehouse wh = warehouseMapper.selectById(assetId);
                if (wh != null) {
                    vo.setAssetCode(wh.getWarehouseCode());
                    vo.setAssetName(wh.getWarehouseName());
                    vo.setStatus(wh.getStatus());
                }
                break;
            }
            default:
                break;
        }
        return vo;
    }
}
