package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mallmanagesystem.common.BusinessException;
import com.mallmanagesystem.entity.ContractHistory;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.mapper.ContractHistoryMapper;
import com.mallmanagesystem.mapper.MerchantContractMapper;
import com.mallmanagesystem.service.IContractHistoryService;
import com.mallmanagesystem.vo.ContractDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContractHistoryServiceImpl extends ServiceImpl<ContractHistoryMapper, ContractHistory>
        implements IContractHistoryService {

    private final ContractHistoryMapper contractHistoryMapper;
    private final MerchantContractMapper merchantContractMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void saveSnapshot(Long contractId, int version, String actionType, Long actionRefId,
                             String changeSummary, String operator) {
        // 获取合同详情
        ContractDetailVO detail = merchantContractMapper.selectContractDetail(contractId);
        if (detail == null) {
            log.warn("保存快照时合同不存在, contractId={}", contractId);
            return;
        }

        // 序列化为JSON
        String snapshotJson;
        try {
            Map<String, Object> snapshot = new HashMap<>();
            snapshot.put("contract", detail);
            snapshotJson = objectMapper.writeValueAsString(snapshot);
        } catch (Exception e) {
            log.error("序列化合同快照失败, contractId={}", contractId, e);
            throw new RuntimeException("序列化合同快照失败");
        }

        ContractHistory history = new ContractHistory();
        history.setContractId(contractId);
        history.setVersion(version);
        history.setActionType(actionType);
        history.setActionRefId(actionRefId);
        history.setSnapshotJson(snapshotJson);
        history.setChangeSummary(changeSummary);
        history.setOperator(operator);

        this.save(history);
        log.info("合同历史快照已保存: contractId={}, version={}, actionType={}", contractId, version, actionType);
    }

    @Override
    public void saveSnapshot(Long contractId, int version, String actionType, Long actionRefId,
                             String changeSummary, String changeDiffJson, String operator) {
        // 获取合同详情
        ContractDetailVO detail = merchantContractMapper.selectContractDetail(contractId);
        if (detail == null) {
            log.warn("保存快照时合同不存在, contractId={}", contractId);
            return;
        }

        // 序列化为JSON
        String snapshotJson;
        try {
            Map<String, Object> snapshot = new HashMap<>();
            snapshot.put("contract", detail);
            snapshotJson = objectMapper.writeValueAsString(snapshot);
        } catch (Exception e) {
            log.error("序列化合同快照失败, contractId={}", contractId, e);
            throw new RuntimeException("序列化合同快照失败");
        }

        ContractHistory history = new ContractHistory();
        history.setContractId(contractId);
        history.setVersion(version);
        history.setActionType(actionType);
        history.setActionRefId(actionRefId);
        history.setSnapshotJson(snapshotJson);
        history.setChangeSummary(changeSummary);
        history.setChangeDiff(changeDiffJson);
        history.setOperator(operator);

        this.save(history);
        log.info("合同历史快照已保存(含diff): contractId={}, version={}, actionType={}", contractId, version, actionType);
    }

    @Override
    public List<ContractHistory> getHistoryList(Long contractId) {
        return contractHistoryMapper.selectByContractId(contractId);
    }

    @Override
    public ContractHistory getHistoryDetail(Long historyId) {
        ContractHistory history = this.getById(historyId);
        if (history == null) {
            throw BusinessException.notFound("历史版本不存在");
        }
        return history;
    }
}
