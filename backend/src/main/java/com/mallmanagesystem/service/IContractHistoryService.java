package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.ContractHistory;

import java.util.List;

public interface IContractHistoryService extends IService<ContractHistory> {

    /**
     * 保存合同历史快照
     */
    void saveSnapshot(Long contractId, int version, String actionType, Long actionRefId, String changeSummary, String operator);

    /**
     * 保存合同历史快照（含结构化变更差异）
     */
    void saveSnapshot(Long contractId, int version, String actionType, Long actionRefId,
                      String changeSummary, String changeDiffJson, String operator);

    /**
     * 查询合同历史版本列表
     */
    List<ContractHistory> getHistoryList(Long contractId);

    /**
     * 获取历史版本详情
     */
    ContractHistory getHistoryDetail(Long historyId);
}
