package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.MerchantContract;
import com.mallmanagesystem.entity.MerchantRenovation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 开业筹备管理服务接口
 */
public interface IRenovationService extends IService<MerchantRenovation> {

    IPage<MerchantRenovation> selectPage(Page<MerchantRenovation> page, MerchantRenovation query, String keyword);

    /**
     * 根据ID查询装修记录（含关联的商户、品牌、铺位、合同信息）
     */
    MerchantRenovation getByIdWithDetails(Long id);

    void createRenovation(MerchantRenovation renovation);

    /**
     * 合同生效后自动创建开业筹备记录（幂等：同一合同不重复创建）
     */
    void createFromContract(MerchantContract contract);

    /**
     * 提交审图（PENDING_ENTRY/REVIEW_REJECTED → PENDING_REVIEW）
     */
    void submitBlueprint(Long id, String submitBy, String blueprintAttachments);

    /**
     * 审图审批（PENDING_REVIEW → REVIEW_APPROVED/REVIEW_REJECTED）
     */
    void reviewBlueprint(Long id, String reviewBy, String result, String rejectReason, String reviewRemark);

    /**
     * 核准进场（REVIEW_APPROVED → RENOVATING）
     */
    void approveEntry(Long id, String entryBy, MerchantRenovation entryInfo);

    /**
     * 完工验收（RENOVATING → PENDING_OPENING 或驳回回到 RENOVATING）
     */
    void completeAndAccept(Long id, String acceptBy, String result, String rejectReason, MerchantRenovation extraInfo);

    /**
     * 确认开业（PENDING_OPENING → OPENED）
     * 联动回写合同开业日期 + 铺位状态
     */
    void confirmOpening(Long id, String openingBy, LocalDate openingDate, MerchantRenovation extraInfo);

    Map<String, Long> getStatistics();

    /**
     * 查询已存在开业筹备记录的合同ID列表（用于前端过滤下拉框防重复）
     */
    List<Long> getExistingContractIds();
}
