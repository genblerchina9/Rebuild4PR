package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.SalesImportResultDTO;
import com.mallmanagesystem.dto.SalesReportSubmitDTO;
import com.mallmanagesystem.entity.MerchantSalesReport;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.entity.SysPayInstrument;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 销售数据上报服务接口
 */
public interface ISalesReportService extends IService<MerchantSalesReport> {

    IPage<MerchantSalesReport> selectPage(Page<MerchantSalesReport> page, MerchantSalesReport query, String keyword);

    MerchantSalesReport getReportDetail(Long id);

    /** 原有接口（向后兼容） */
    void submitReport(MerchantSalesReport report);

    /** 新接口：统一提交（简化/完整模式） */
    void submitReportV2(SalesReportSubmitDTO dto, String username);

    void updateReport(MerchantSalesReport report);

    /** 新接口：统一更新 */
    void updateReportV2(SalesReportSubmitDTO dto);

    void withdrawReport(Long id);

    void approveReport(Long id, String reviewer);

    void rejectReport(Long id, String reviewer, String rejectReason);

    void batchApprove(List<Long> ids, String reviewer);

    Map<String, Long> getStatistics(String reportMonth);

    byte[] generateImportTemplate();

    SalesImportResultDTO validateImportData(MultipartFile file);

    SalesImportResultDTO confirmImportData(String importId);

    void uploadAttachment(Long id, MultipartFile file);

    void deleteAttachment(Long id, String fileUrl);

    BigDecimal getApprovedSalesTotal(Long contractId, String yearMonth);

    Map<String, BigDecimal> getApprovedSalesTotalMap(Long contractId);

    /** 获取合同关联的商品列表（租赁返回默认+全部绑定，联营返回全部绑定） */
    List<MerchantProduct> getProductsByContractId(Long contractId);

    /** 获取启用的支付方式列表（复用 sys_pay_instrument） */
    List<SysPayInstrument> getActivePaymentMethods();

    /** 生成交易号 */
    String generateTransactionNo();

    /** 更新销售明细（先删后插） */
    void updateReportItems(Long reportId, List<Map<String, Object>> itemsRaw);

    /** 更新支付明细（先删后插） */
    void updateReportPayments(Long reportId, List<Map<String, Object>> paymentsRaw);
}
