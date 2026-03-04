package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.dto.SalesImportResultDTO;
import com.mallmanagesystem.entity.MerchantSalesReport;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 销售数据上报服务接口
 *
 * @author system
 * @since 2026-02-27
 */
public interface ISalesReportService extends IService<MerchantSalesReport> {

    /**
     * 分页查询销售上报记录（含关联信息）
     *
     * @param page 分页参数
     * @param query 查询条件实体
     * @param keyword 关键字搜索
     * @return 分页结果
     */
    IPage<MerchantSalesReport> selectPage(Page<MerchantSalesReport> page, MerchantSalesReport query, String keyword);

    /**
     * 根据ID查询上报详情（含关联商户、品牌、铺位、合同信息）
     *
     * @param id 记录ID
     * @return 上报详情
     */
    MerchantSalesReport getReportDetail(Long id);

    /**
     * 提交销售上报
     *
     * @param report 上报实体
     */
    void submitReport(MerchantSalesReport report);

    /**
     * 修改销售上报（仅PENDING状态可修改）
     *
     * @param report 上报实体
     */
    void updateReport(MerchantSalesReport report);

    /**
     * 撤回销售上报（仅PENDING状态可撤回，逻辑删除）
     *
     * @param id 上报记录ID
     */
    void withdrawReport(Long id);

    /**
     * 审核通过（PENDING -> APPROVED）
     *
     * @param id 上报记录ID
     * @param reviewer 审核人
     */
    void approveReport(Long id, String reviewer);

    /**
     * 审核驳回（PENDING -> REJECTED）
     *
     * @param id 上报记录ID
     * @param reviewer 审核人
     * @param rejectReason 驳回原因（必填）
     */
    void rejectReport(Long id, String reviewer, String rejectReason);

    /**
     * 批量审核通过
     *
     * @param ids 上报记录ID列表
     * @param reviewer 审核人
     */
    void batchApprove(List<Long> ids, String reviewer);

    /**
     * 获取销售上报统计数据
     *
     * @param reportMonth 上报月份（YYYY-MM）
     * @return 统计数据 {PENDING: x, APPROVED: y, REJECTED: z, unreported: w}
     */
    Map<String, Long> getStatistics(String reportMonth);

    /**
     * 生成Excel导入模板
     *
     * @return Excel字节数组
     */
    byte[] generateImportTemplate();

    /**
     * 校验导入数据（缓存到内存，返回importId）
     *
     * @param file 上传的Excel文件
     * @return 导入结果DTO
     */
    SalesImportResultDTO validateImportData(MultipartFile file);

    /**
     * 确认导入（根据importId获取缓存数据并批量保存）
     *
     * @param importId 导入ID
     * @return 导入结果DTO
     */
    SalesImportResultDTO confirmImportData(String importId);

    /**
     * 上传附件
     *
     * @param id 上报记录ID
     * @param file 上传的文件
     */
    void uploadAttachment(Long id, MultipartFile file);

    /**
     * 删除附件
     *
     * @param id 上报记录ID
     * @param fileUrl 文件URL
     */
    void deleteAttachment(Long id, String fileUrl);

    /**
     * 获取合同指定月份的已审核销售总额
     *
     * @param contractId 合同ID
     * @param yearMonth  年月(YYYY-MM)
     * @return 已审核销售总额，无数据返回null
     */
    BigDecimal getApprovedSalesTotal(Long contractId, String yearMonth);

    /**
     * 批量获取合同所有月份的已审核销售总额（消除N+1查询）
     *
     * @param contractId 合同ID
     * @return Map&lt;yearMonth, salesTotal&gt;，按月份聚合
     */
    Map<String, BigDecimal> getApprovedSalesTotalMap(Long contractId);
}
