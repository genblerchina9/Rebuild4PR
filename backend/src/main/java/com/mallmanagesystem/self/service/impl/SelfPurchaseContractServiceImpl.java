package com.mallmanagesystem.self.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.self.dto.SelfPurchaseContractDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractFeeDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractItemDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractQueryDTO;
import com.mallmanagesystem.self.dto.SelfPurchaseContractTerminateDTO;
import com.mallmanagesystem.self.entity.SelfPurchaseContract;
import com.mallmanagesystem.self.entity.SelfPurchaseContractFee;
import com.mallmanagesystem.self.entity.SelfPurchaseContractItem;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractFeeMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractItemMapper;
import com.mallmanagesystem.self.mapper.SelfPurchaseContractMapper;
import com.mallmanagesystem.mapper.SysOrganizationMapper;
import com.mallmanagesystem.mapper.MerchantProductSkuMapper;
import com.mallmanagesystem.entity.SysOrganization;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.MerchantProductSku;
import com.mallmanagesystem.mapper.MerchantProductMapper;
import com.mallmanagesystem.self.service.ISelfPurchaseContractService;
import com.mallmanagesystem.workflow.service.IWorkflowService;
import com.mallmanagesystem.self.vo.SelfPurchaseContractFeeVO;
import com.mallmanagesystem.self.vo.SelfPurchaseContractItemVO;
import com.mallmanagesystem.self.vo.SelfPurchaseContractVO;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.vo.ContractChainVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SelfPurchaseContractServiceImpl extends ServiceImpl<SelfPurchaseContractMapper, SelfPurchaseContract>
        implements ISelfPurchaseContractService {

    private final SelfPurchaseContractItemMapper itemMapper;
    private final SelfPurchaseContractFeeMapper feeMapper;
    private final IWorkflowService workflowService;
    private final SysOrganizationMapper organizationMapper;
    private final MerchantProductMapper merchantProductMapper;
    private final MerchantProductSkuMapper merchantProductSkuMapper;

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter CONTRACT_NO_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final Map<String, String> STATUS_LABELS = new HashMap<>();
    static {
        STATUS_LABELS.put("DRAFT", "草稿");
        STATUS_LABELS.put("PENDING", "审批中");
        STATUS_LABELS.put("ACTIVE", "已生效");
        STATUS_LABELS.put("REJECTED", "已驳回");
        STATUS_LABELS.put("TERMINATED", "已终止");
        STATUS_LABELS.put("EXPIRED", "已到期");
        STATUS_LABELS.put("CANCELLED", "已取消");
    }

    private static final Map<String, String> CONTRACT_TYPE_LABELS = new HashMap<>();
    static {
        CONTRACT_TYPE_LABELS.put("NEW", "新签");
        CONTRACT_TYPE_LABELS.put("RENEWAL", "续签");
        CONTRACT_TYPE_LABELS.put("AMENDMENT", "变更");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Long> create(SelfPurchaseContractDTO dto) {
        SelfPurchaseContract entity = new SelfPurchaseContract();
        BeanUtils.copyProperties(dto, entity);

        entity.setContractNo(generateContractNo());
        entity.setStatus("DRAFT");
        entity.setContractType(dto.getContractType() != null ? dto.getContractType() : "NEW");
        entity.setVersion(dto.getVersion() != null ? dto.getVersion() : 1);
        entity.setOrgId(SecurityUtils.getCurrentOrgId());
        entity.setCreateBy(SecurityUtils.getCurrentUsername());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());

        parseDates(dto, entity);

        // 计算明细总额
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            BigDecimal total = BigDecimal.ZERO;
            for (SelfPurchaseContractItemDTO item : dto.getItems()) {
                if (item.getAmount() != null) {
                    total = total.add(item.getAmount());
                }
            }
            entity.setTotalAmount(total);
        }

        baseMapper.insert(entity);

        // 设置根合同ID为自身
        if (entity.getRootContractId() == null) {
            SelfPurchaseContract updateRoot = new SelfPurchaseContract();
            updateRoot.setId(entity.getId());
            updateRoot.setRootContractId(entity.getId());
            baseMapper.updateById(updateRoot);
        }

        // 保存明细行
        saveItems(entity.getId(), dto.getItems());
        // 保存费用项
        saveFees(entity.getId(), dto.getFees());

        return Result.success(entity.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> update(SelfPurchaseContractDTO dto) {
        if (dto.getId() == null) {
            return Result.error("合同ID不能为空");
        }
        SelfPurchaseContract existing = baseMapper.selectById(dto.getId());
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可修改");
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        BeanUtils.copyProperties(dto, entity);
        entity.setOrgId(existing.getOrgId() != null ? existing.getOrgId() : SecurityUtils.getCurrentOrgId());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        parseDates(dto, entity);

        // 计算明细总额
        if (dto.getItems() != null && !dto.getItems().isEmpty()) {
            BigDecimal total = BigDecimal.ZERO;
            for (SelfPurchaseContractItemDTO item : dto.getItems()) {
                if (item.getAmount() != null) {
                    total = total.add(item.getAmount());
                }
            }
            entity.setTotalAmount(total);
        }

        baseMapper.updateById(entity);

        // 删除旧明细再重新插入
        itemMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractItem>()
                .eq(SelfPurchaseContractItem::getContractId, dto.getId()));
        feeMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractFee>()
                .eq(SelfPurchaseContractFee::getContractId, dto.getId()));

        saveItems(dto.getId(), dto.getItems());
        saveFees(dto.getId(), dto.getFees());

        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> delete(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可删除");
        }

        itemMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractItem>()
                .eq(SelfPurchaseContractItem::getContractId, id));
        feeMapper.delete(new LambdaQueryWrapper<SelfPurchaseContractFee>()
                .eq(SelfPurchaseContractFee::getContractId, id));
        baseMapper.deleteById(id);

        return Result.success();
    }

    @Override
    public Result<SelfPurchaseContractVO> detail(Long id) {
        SelfPurchaseContract entity = baseMapper.selectById(id);
        if (entity == null) {
            return Result.error("采购合同不存在");
        }
        SelfPurchaseContractVO vo = convertToVO(entity);

        // 加载明细行（只显示已审核商品的明细）
        List<SelfPurchaseContractItem> items = itemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContractItem>()
                        .eq(SelfPurchaseContractItem::getContractId, id)
                        .orderByAsc(SelfPurchaseContractItem::getSortOrder));
        List<SelfPurchaseContractItemVO> itemVOs = new ArrayList<SelfPurchaseContractItemVO>();
        for (SelfPurchaseContractItem item : items) {
            MerchantProduct mp = merchantProductMapper.selectById(item.getProductId());
            if (mp != null && "APPROVED".equals(mp.getApprovalStatus())) {
                itemVOs.add(convertItemToVO(item));
            }
        }
        vo.setItems(itemVOs);

        // 加载费用项
        List<SelfPurchaseContractFee> fees = feeMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContractFee>()
                        .eq(SelfPurchaseContractFee::getContractId, id)
                        .orderByAsc(SelfPurchaseContractFee::getSortOrder));
        vo.setFees(fees.stream().map(this::convertFeeToVO).collect(Collectors.toList()));

        return Result.success(vo);
    }

    @Override
    public Result<PageResult<SelfPurchaseContractVO>> page(SelfPurchaseContractQueryDTO dto) {
        Page<SelfPurchaseContract> page = new Page<>(dto.getPageNum(), dto.getPageSize());

        LambdaQueryWrapper<SelfPurchaseContract> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(dto.getKeyword())) {
            wrapper.and(w -> w
                    .like(SelfPurchaseContract::getContractNo, dto.getKeyword())
                    .or()
                    .like(SelfPurchaseContract::getSupplierName, dto.getKeyword())
            );
        }
        if (dto.getSupplierId() != null) {
            wrapper.eq(SelfPurchaseContract::getSupplierId, dto.getSupplierId());
        }
        if (StringUtils.hasText(dto.getPurchaseMode())) {
            wrapper.eq(SelfPurchaseContract::getPurchaseMode, dto.getPurchaseMode());
        }
        if (StringUtils.hasText(dto.getStatus())) {
            wrapper.eq(SelfPurchaseContract::getStatus, dto.getStatus());
        }
        if (StringUtils.hasText(dto.getStartDate())) {
            wrapper.ge(SelfPurchaseContract::getStartDate, LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            wrapper.le(SelfPurchaseContract::getEndDate, LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        wrapper.orderByDesc(SelfPurchaseContract::getCreateTime);

        baseMapper.selectPage(page, wrapper);

        List<SelfPurchaseContractVO> voList = page.getRecords().stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());

        PageResult<SelfPurchaseContractVO> pageResult = new PageResult<>(
                voList, page.getTotal(), page.getSize(), page.getCurrent());
        return Result.success(pageResult);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> submit(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return Result.error("仅草稿状态可提交");
        }

        if (workflowService != null) {
            Map<String, Object> variables = new HashMap<String, Object>();
            variables.put("contractNo", existing.getContractNo());
            try {
                Long instanceId = workflowService.startProcess(
                        null, "PURCHASE_CONTRACT", id,
                        "采购合同审批-" + existing.getContractNo(), variables);
                log.info("采购合同审批流程已启动, contractId={}, contractNo={}, processInstanceId={}",
                        id, existing.getContractNo(), instanceId);
            } catch (Exception e) {
                log.warn("工作流启动失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
                SelfPurchaseContract entity = new SelfPurchaseContract();
                entity.setId(id);
                entity.setStatus("PENDING");
                entity.setUpdateBy(SecurityUtils.getCurrentUsername());
                baseMapper.updateById(entity);
            }
        } else {
            log.info("工作流服务不可用，使用降级模式");
            SelfPurchaseContract entity = new SelfPurchaseContract();
            entity.setId(id);
            entity.setStatus("PENDING");
            entity.setUpdateBy(SecurityUtils.getCurrentUsername());
            baseMapper.updateById(entity);
        }
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> cancel(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"DRAFT".equals(existing.getStatus()) && !"PENDING".equals(existing.getStatus())) {
            return Result.error("仅草稿或审批中状态可取消");
        }

        // 审批中状态，尝试撤回工作流
        if ("PENDING".equals(existing.getStatus()) && workflowService != null && existing.getWorkflowInstanceId() != null) {
            try {
                workflowService.withdrawProcess(existing.getWorkflowInstanceId(), "取消合同-撤回审批");
                log.info("采购合同审批已撤回, contractId={}", id);
                return Result.success();
            } catch (Exception e) {
                log.warn("工作流撤回失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
            }
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        entity.setId(id);
        entity.setStatus("CANCELLED");
        entity.setWorkflowInstanceId(null);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> withdraw(Long id) {
        SelfPurchaseContract existing = baseMapper.selectById(id);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            return Result.error("仅审批中状态可撤回");
        }

        if (workflowService != null && existing.getWorkflowInstanceId() != null) {
            try {
                workflowService.withdrawProcess(existing.getWorkflowInstanceId(), "申请人撤回");
                log.info("采购合同审批已撤回, contractId={}", id);
                return Result.success();
            } catch (Exception e) {
                log.warn("工作流撤回失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
            }
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        entity.setId(id);
        entity.setStatus("DRAFT");
        entity.setWorkflowInstanceId(null);
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);
        return Result.success();
    }

    @Override
    public Result<List<SelfPurchaseContractItemVO>> getItemsByProduct(Long productId) {
        List<SelfPurchaseContractItemVO> items = itemMapper.selectByProductId(productId);
        return Result.success(items);
    }

    @Override
    public List<SelfPurchaseContractItem> getItemsByContractId(Long contractId) {
        return itemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContractItem>()
                        .eq(SelfPurchaseContractItem::getContractId, contractId)
                        .orderByAsc(SelfPurchaseContractItem::getSortOrder));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<SelfPurchaseContractVO> renewContract(Long contractId) {
        SelfPurchaseContract original = baseMapper.selectById(contractId);
        if (original == null) {
            return Result.error("采购合同不存在");
        }
        if (!"ACTIVE".equals(original.getStatus()) && !"EXPIRED".equals(original.getStatus())) {
            return Result.error("仅生效中或已到期的合同可以续签");
        }

        Long rootId = original.getRootContractId() != null ? original.getRootContractId() : original.getId();

        // 检查是否已有续签草稿
        SelfPurchaseContract existingDraft = baseMapper.selectOne(
                new LambdaQueryWrapper<SelfPurchaseContract>()
                        .eq(SelfPurchaseContract::getParentContractId, contractId)
                        .eq(SelfPurchaseContract::getContractType, "RENEWAL")
                        .in(SelfPurchaseContract::getStatus, "DRAFT", "PENDING")
                        .last("LIMIT 1"));
        if (existingDraft != null) {
            return detail(existingDraft.getId());
        }

        // 复制合同数据
        SelfPurchaseContract renewal = new SelfPurchaseContract();
        BeanUtils.copyProperties(original, renewal,
                "id", "contractNo", "status", "workflowInstanceId",
                "contractType", "parentContractId", "rootContractId", "version",
                "createBy", "createTime", "updateBy", "updateTime", "terminationReason");

        renewal.setContractType("RENEWAL");
        renewal.setParentContractId(contractId);
        renewal.setRootContractId(rootId);
        renewal.setVersion(original.getVersion() + 1);
        renewal.setStatus("DRAFT");
        renewal.setWorkflowInstanceId(null);
        renewal.setTerminationReason(null);
        renewal.setCreateBy(SecurityUtils.getCurrentUsername());
        renewal.setUpdateBy(SecurityUtils.getCurrentUsername());

        // 续签编号
        int renewalSeq = countByType(rootId, "RENEWAL") + 1;
        renewal.setContractNo("XQ-" + stripPrefix(original.getContractNo()) + "-" + String.format("%02d", renewalSeq));

        // 日期: 原合同结束日+1天开始，保持同样期限
        if (original.getEndDate() != null) {
            renewal.setStartDate(original.getEndDate().plusDays(1));
            if (original.getStartDate() != null) {
                long days = ChronoUnit.DAYS.between(original.getStartDate(), original.getEndDate());
                renewal.setEndDate(renewal.getStartDate().plusDays(days));
            }
        }

        baseMapper.insert(renewal);
        copyItemsAndFees(original.getId(), renewal.getId());

        log.info("续签采购合同草稿: {} -> {}", original.getContractNo(), renewal.getContractNo());
        return detail(renewal.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<SelfPurchaseContractVO> amendContract(Long contractId) {
        SelfPurchaseContract original = baseMapper.selectById(contractId);
        if (original == null) {
            return Result.error("采购合同不存在");
        }
        if (!"ACTIVE".equals(original.getStatus())) {
            return Result.error("仅生效中的合同可以变更");
        }

        Long rootId = original.getRootContractId() != null ? original.getRootContractId() : original.getId();

        SelfPurchaseContract existingDraft = baseMapper.selectOne(
                new LambdaQueryWrapper<SelfPurchaseContract>()
                        .eq(SelfPurchaseContract::getParentContractId, contractId)
                        .eq(SelfPurchaseContract::getContractType, "AMENDMENT")
                        .in(SelfPurchaseContract::getStatus, "DRAFT", "PENDING")
                        .last("LIMIT 1"));
        if (existingDraft != null) {
            return detail(existingDraft.getId());
        }

        SelfPurchaseContract amendment = new SelfPurchaseContract();
        BeanUtils.copyProperties(original, amendment,
                "id", "contractNo", "status", "workflowInstanceId",
                "contractType", "parentContractId", "rootContractId", "version",
                "createBy", "createTime", "updateBy", "updateTime", "terminationReason");

        amendment.setContractType("AMENDMENT");
        amendment.setParentContractId(contractId);
        amendment.setRootContractId(rootId);
        amendment.setVersion(original.getVersion() + 1);
        amendment.setStatus("DRAFT");
        amendment.setWorkflowInstanceId(null);
        amendment.setTerminationReason(null);
        amendment.setCreateBy(SecurityUtils.getCurrentUsername());
        amendment.setUpdateBy(SecurityUtils.getCurrentUsername());

        int amendSeq = countByType(rootId, "AMENDMENT") + 1;
        amendment.setContractNo("BG-" + stripPrefix(original.getContractNo()) + "-" + String.format("%02d", amendSeq));

        baseMapper.insert(amendment);
        copyItemsAndFees(original.getId(), amendment.getId());

        log.info("变更采购合同草稿: {} -> {}", original.getContractNo(), amendment.getContractNo());
        return detail(amendment.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<Void> terminateContract(Long contractId, SelfPurchaseContractTerminateDTO dto) {
        SelfPurchaseContract existing = baseMapper.selectById(contractId);
        if (existing == null) {
            return Result.error("采购合同不存在");
        }
        if (!"ACTIVE".equals(existing.getStatus())) {
            return Result.error("仅生效中的合同可以终止");
        }

        SelfPurchaseContract entity = new SelfPurchaseContract();
        entity.setId(contractId);
        entity.setStatus("TERMINATED");
        entity.setTerminationReason(dto.getTerminationReason());
        entity.setUpdateBy(SecurityUtils.getCurrentUsername());
        baseMapper.updateById(entity);

        log.info("采购合同已终止: contractId={}, reason={}", contractId, dto.getTerminationReason());
        return Result.success();
    }

    @Override
    public Result<ContractChainVO> getContractChain(Long contractId) {
        SelfPurchaseContract contract = baseMapper.selectById(contractId);
        if (contract == null) {
            return Result.error("采购合同不存在");
        }

        Long rootId = contract.getRootContractId() != null ? contract.getRootContractId() : contract.getId();

        List<SelfPurchaseContract> chainContracts = baseMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContract>()
                        .and(w -> w.eq(SelfPurchaseContract::getId, rootId)
                                .or()
                                .eq(SelfPurchaseContract::getRootContractId, rootId))
                        .orderByAsc(SelfPurchaseContract::getCreateTime));

        ContractChainVO chainVO = new ContractChainVO();
        List<ContractChainVO.ChainNode> chainNodes = new ArrayList<>();
        for (SelfPurchaseContract c : chainContracts) {
            ContractChainVO.ChainNode node = new ContractChainVO.ChainNode();
            node.setId(c.getId());
            node.setContractNo(c.getContractNo());
            node.setContractType(c.getContractType());
            node.setContractStatus(c.getStatus());
            node.setVersion(c.getVersion());
            node.setContractStart(c.getStartDate());
            node.setContractEnd(c.getEndDate());
            node.setCreateTime(c.getCreateTime());
            node.setCurrent(c.getId().equals(contractId));
            chainNodes.add(node);
        }
        chainVO.setChain(chainNodes);
        chainVO.setHistories(new ArrayList<>());

        return Result.success(chainVO);
    }

    // ========== helpers ==========

    private void copyItemsAndFees(Long sourceContractId, Long targetContractId) {
        String username = SecurityUtils.getCurrentUsername();
        // 复制明细行
        List<SelfPurchaseContractItem> sourceItems = itemMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContractItem>()
                        .eq(SelfPurchaseContractItem::getContractId, sourceContractId)
                        .orderByAsc(SelfPurchaseContractItem::getSortOrder));
        int sort = 0;
        for (SelfPurchaseContractItem src : sourceItems) {
            src.setId(null);
            src.setContractId(targetContractId);
            src.setSortOrder(sort++);
            src.setCreateBy(username);
            src.setUpdateBy(username);
            itemMapper.insert(src);
        }
        // 复制费用项
        List<SelfPurchaseContractFee> sourceFees = feeMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContractFee>()
                        .eq(SelfPurchaseContractFee::getContractId, sourceContractId)
                        .orderByAsc(SelfPurchaseContractFee::getSortOrder));
        sort = 0;
        for (SelfPurchaseContractFee src : sourceFees) {
            src.setId(null);
            src.setContractId(targetContractId);
            src.setSortOrder(sort++);
            src.setCreateBy(username);
            src.setUpdateBy(username);
            feeMapper.insert(src);
        }
    }

    private int countByType(Long rootId, String contractType) {
        return Math.toIntExact(baseMapper.selectCount(
                new LambdaQueryWrapper<SelfPurchaseContract>()
                        .eq(SelfPurchaseContract::getRootContractId, rootId)
                        .eq(SelfPurchaseContract::getContractType, contractType)));
    }

    private String stripPrefix(String contractNo) {
        if (contractNo == null) return "";
        if (contractNo.startsWith("XQ-") || contractNo.startsWith("BG-")) {
            int lastDash = contractNo.lastIndexOf('-');
            if (lastDash > 3) return contractNo.substring(3, lastDash);
        }
        return contractNo;
    }

    private void parseDates(SelfPurchaseContractDTO dto, SelfPurchaseContract entity) {
        if (StringUtils.hasText(dto.getStartDate())) {
            entity.setStartDate(LocalDate.parse(dto.getStartDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getEndDate())) {
            entity.setEndDate(LocalDate.parse(dto.getEndDate(), DATE_FORMATTER));
        }
        if (StringUtils.hasText(dto.getSignDate())) {
            entity.setSignDate(LocalDate.parse(dto.getSignDate(), DATE_FORMATTER));
        }
    }

    private void saveItems(Long contractId, List<SelfPurchaseContractItemDTO> items) {
        if (items == null || items.isEmpty()) return;
        String username = SecurityUtils.getCurrentUsername();
        int sort = 0;
        for (SelfPurchaseContractItemDTO dto : items) {
            SelfPurchaseContractItem entity = new SelfPurchaseContractItem();
            BeanUtils.copyProperties(dto, entity);
            entity.setId(null);
            entity.setContractId(contractId);
            entity.setSortOrder(sort++);
            entity.setCreateBy(username);
            entity.setUpdateBy(username);
            itemMapper.insert(entity);
        }
    }

    private void saveFees(Long contractId, List<SelfPurchaseContractFeeDTO> fees) {
        if (fees == null || fees.isEmpty()) return;
        String username = SecurityUtils.getCurrentUsername();
        int sort = 0;
        for (SelfPurchaseContractFeeDTO dto : fees) {
            SelfPurchaseContractFee entity = new SelfPurchaseContractFee();
            BeanUtils.copyProperties(dto, entity);
            entity.setId(null);
            entity.setContractId(contractId);
            entity.setSortOrder(sort++);
            entity.setCreateBy(username);
            entity.setUpdateBy(username);
            feeMapper.insert(entity);
        }
    }

    private String generateContractNo() {
        String datePart = LocalDate.now().format(CONTRACT_NO_DATE);
        String prefix = "PCG" + datePart;

        LambdaQueryWrapper<SelfPurchaseContract> wrapper = new LambdaQueryWrapper<>();
        wrapper.likeRight(SelfPurchaseContract::getContractNo, prefix)
                .orderByDesc(SelfPurchaseContract::getContractNo)
                .last("LIMIT 1");
        SelfPurchaseContract last = baseMapper.selectOne(wrapper);

        int seq = 1;
        if (last != null && last.getContractNo() != null) {
            String lastNo = last.getContractNo();
            String seqStr = lastNo.substring(prefix.length());
            try {
                seq = Integer.parseInt(seqStr) + 1;
            } catch (NumberFormatException e) {
                seq = 1;
            }
        }
        return prefix + String.format("%04d", seq);
    }

    private SelfPurchaseContractVO convertToVO(SelfPurchaseContract entity) {
        SelfPurchaseContractVO vo = new SelfPurchaseContractVO();
        BeanUtils.copyProperties(entity, vo);
        if (entity.getOrgId() != null) {
            SysOrganization org = organizationMapper.selectById(entity.getOrgId());
            if (org != null) {
                vo.setOrgName(org.getOrgName());
            }
        }
        vo.setStatusLabel(STATUS_LABELS.get(entity.getStatus()));
        vo.setContractTypeLabel(CONTRACT_TYPE_LABELS.get(entity.getContractType()));
        if (entity.getStartDate() != null) {
            vo.setStartDate(entity.getStartDate().format(DATE_FORMATTER));
        }
        if (entity.getEndDate() != null) {
            vo.setEndDate(entity.getEndDate().format(DATE_FORMATTER));
        }
        if (entity.getSignDate() != null) {
            vo.setSignDate(entity.getSignDate().format(DATE_FORMATTER));
        }
        if (entity.getCreateTime() != null) {
            vo.setCreateTime(entity.getCreateTime().format(FORMATTER));
        }
        return vo;
    }

    private SelfPurchaseContractItemVO convertItemToVO(SelfPurchaseContractItem entity) {
        SelfPurchaseContractItemVO vo = new SelfPurchaseContractItemVO();
        BeanUtils.copyProperties(entity, vo);
        // Populate skuBarcode from merchant_product_sku
        if (entity.getProductId() != null) {
            MerchantProductSku sku = merchantProductSkuMapper.selectOne(
                    new LambdaQueryWrapper<MerchantProductSku>()
                            .eq(MerchantProductSku::getProductId, entity.getProductId())
                            .eq(MerchantProductSku::getIsDefault, 1)
                            .last("LIMIT 1"));
            if (sku != null) {
                vo.setSkuBarcode(sku.getSkuBarcode());
            }
        }
        return vo;
    }

    private SelfPurchaseContractFeeVO convertFeeToVO(SelfPurchaseContractFee entity) {
        SelfPurchaseContractFeeVO vo = new SelfPurchaseContractFeeVO();
        BeanUtils.copyProperties(entity, vo);
        return vo;
    }

    @Override
    public Result<List<SelfPurchaseContractVO>> getActiveContracts() {
        List<SelfPurchaseContract> list = baseMapper.selectList(
                new LambdaQueryWrapper<SelfPurchaseContract>()
                        .eq(SelfPurchaseContract::getStatus, "ACTIVE")
                        .orderByDesc(SelfPurchaseContract::getCreateTime));
        List<SelfPurchaseContractVO> voList = new ArrayList<SelfPurchaseContractVO>();
        for (SelfPurchaseContract entity : list) {
            voList.add(convertToVO(entity));
        }
        return Result.success(voList);
    }
}
