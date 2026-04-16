package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.AssetSplitOrderDTO;
import com.mallmanagesystem.entity.AssetSplitOrder;

public interface IAssetSplitOrderService extends IService<AssetSplitOrder> {

    AssetSplitOrder createOrder(AssetSplitOrderDTO dto);

    AssetSplitOrder updateOrder(AssetSplitOrderDTO dto);

    void submitOrder(Long id);

    void approveOrder(Long id, String comment);

    void rejectOrder(Long id, String comment);

    void cancelOrder(Long id);

    void deleteOrder(Long id);

    PageResult<AssetSplitOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize);

    AssetSplitOrder getDetail(Long id);

    java.util.Map<String, Object> checkAssetEligible(String assetType, Long assetId);
}
