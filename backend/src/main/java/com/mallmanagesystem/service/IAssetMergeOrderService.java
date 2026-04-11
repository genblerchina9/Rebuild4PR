package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.dto.AssetMergeOrderDTO;
import com.mallmanagesystem.entity.AssetMergeOrder;

public interface IAssetMergeOrderService extends IService<AssetMergeOrder> {

    AssetMergeOrder createOrder(AssetMergeOrderDTO dto);

    AssetMergeOrder updateOrder(AssetMergeOrderDTO dto);

    void submitOrder(Long id);

    void approveOrder(Long id, String comment);

    void rejectOrder(Long id, String comment);

    void cancelOrder(Long id);

    void deleteOrder(Long id);

    PageResult<AssetMergeOrder> pageOrders(Long floorId, String status, int pageNum, int pageSize);

    AssetMergeOrder getDetail(Long id);
}
