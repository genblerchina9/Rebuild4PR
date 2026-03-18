package com.mallmanagesystem.invoice.baiwangqingyun;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.mallmanagesystem.invoice.InvoicePlatformService;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 百望青云开票服务实现
 * <p>
 * 百望青云与百旺V3是两个独立的平台：
 * - 百旺V3（BAIWANG）：SaaS公有云，SHA256签名
 * - 百望青云（BAIWANG_QINGYUN）：本地化部署，SM4加密
 * </p>
 * <p>
 * 通过配置 invoice.platform 切换：BAIWANG / BAIWANG_QINGYUN / NUONUO
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QingyunInvoiceServiceImpl implements InvoicePlatformService {

    private final QingyunHttpClient httpClient;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public String getPlatformCode() {
        return "BAIWANG_QINGYUN";
    }

    @Override
    public InvoiceResult issue(InvoiceIssueCommand command) {
        try {
            log.info("百望青云开票请求 - 业务单号: {}, 购方: {}", command.getBillNo(), command.getBuyerName());

            // 转换为百望青云请求格式
            Map<String, Object> request = convertToQingyunRequest(command);

            // 调用接口
            Map<String, Object> response = httpClient.post("/qing-yun/invoice/issue", request, Map.class);

            // 解析响应
            return parseIssueResponse(response);

        } catch (QingyunApiException e) {
            log.error("百望青云开票失败 - 业务单号: {}, 错误码: {}, 错误信息: {}",
                    command.getBillNo(), e.getCode(), e.getMessage());
            return InvoiceResult.failed(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("百望青云开票异常 - 业务单号: {}, 错误: {}", command.getBillNo(), e.getMessage(), e);
            return InvoiceResult.failed("INVOICE_ISSUE_FAILED", "开具发票失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult redFlush(RedFlushCommand command) {
        try {
            log.info("百望青云红冲请求 - 原发票号码: {}", command.getOriginalInvoiceNo());

            // 构建红冲请求
            Map<String, Object> request = new HashMap<>();
            request.put("orderNo", command.getBillNo());
            request.put("taxNo", httpClient.getDefaultTaxNo());
            request.put("originalInvoiceNo", command.getOriginalInvoiceNo());
            request.put("redReason", command.getReason());

            // 调用接口
            Map<String, Object> response = httpClient.post("/qing-yun/invoice/fast-issue-red", request, Map.class);

            return parseIssueResponse(response);

        } catch (QingyunApiException e) {
            log.error("百望青云红冲失败 - 原发票号码: {}, 错误码: {}, 错误信息: {}",
                    command.getOriginalInvoiceNo(), e.getCode(), e.getMessage());
            return InvoiceResult.failed(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("百望青云红冲异常 - 原发票号码: {}, 错误: {}", command.getOriginalInvoiceNo(), e.getMessage(), e);
            return InvoiceResult.failed("RED_FLUSH_FAILED", "红冲发票失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult query(String billNo, String invoiceNo, String queryType) {
        try {
            log.info("百望青云查询请求 - 业务单号: {}, 发票号码: {}", billNo, invoiceNo);

            // 构建查询请求
            Map<String, Object> request = new HashMap<>();
            request.put("taxNo", httpClient.getDefaultTaxNo());

            if (StrUtil.isNotBlank(billNo)) {
                request.put("orderNo", billNo);
            }
            if (StrUtil.isNotBlank(invoiceNo)) {
                request.put("invoiceNo", invoiceNo);
            }

            // 调用接口
            Map<String, Object> response = httpClient.post("/qing-yun/invoice/query", request, Map.class);

            return parseQueryResponse(response);

        } catch (QingyunApiException e) {
            log.error("百望青云查询失败 - 业务单号: {}, 错误码: {}, 错误信息: {}",
                    billNo, e.getCode(), e.getMessage());
            return InvoiceResult.failed(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("百望青云查询异常 - 业务单号: {}, 错误: {}", billNo, e.getMessage(), e);
            return InvoiceResult.failed("QUERY_FAILED", "查询发票失败: " + e.getMessage());
        }
    }

    @Override
    public void deliver(DeliverCommand command) {
        try {
            log.info("百望青云交付请求 - 发票号码: {}", command.getInvoiceNo());

            // 构建交付请求
            Map<String, Object> request = new HashMap<>();
            request.put("taxNo", httpClient.getDefaultTaxNo());
            request.put("invoiceNo", command.getInvoiceNo());

            // 交付方式
            List<String> pushTypes = new ArrayList<>();
            if ("1".equals(command.getDeliverType())) {
                pushTypes.add("1"); // 微信卡包
            } else if ("2".equals(command.getDeliverType())) {
                pushTypes.add("2"); // 邮箱
                request.put("buyerEmail", command.getBuyerEmail());
            } else if ("3".equals(command.getDeliverType())) {
                pushTypes.add("3"); // 手机短信
                request.put("buyerPhone", command.getBuyerPhone());
            }
            request.put("pushTypes", pushTypes);

            // 调用接口
            Map<String, Object> response = httpClient.post("/qing-yun/invoice/push", request, Map.class);

            log.info("百望青云交付成功 - 发票号码: {}", command.getInvoiceNo());

        } catch (Exception e) {
            log.error("百望青云交付失败 - 发票号码: {}, 错误: {}", command.getInvoiceNo(), e.getMessage(), e);
            throw new RuntimeException("补推发票失败: " + e.getMessage(), e);
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 转换为百望青云开票请求格式
     */
    private Map<String, Object> convertToQingyunRequest(InvoiceIssueCommand command) {
        Map<String, Object> request = new HashMap<>();

        // 订单信息
        request.put("orderNo", command.getBillNo());
        request.put("orderDateTime", LocalDateTime.now().format(DATE_TIME_FORMATTER));

        // 销方信息
        request.put("taxNo", httpClient.getDefaultTaxNo());

        // 发票类型
        request.put("invoiceType", "1"); // 1=蓝票
        // invoiceTypeCode: 02=数电普票, 03=数电专票
        String invoiceTypeCode = "1".equals(command.getInvoiceType()) ? "02" : "03";
        request.put("invoiceTypeCode", invoiceTypeCode);

        // 购方信息
        request.put("buyerName", command.getBuyerName());
        if (StrUtil.isNotBlank(command.getBuyerTaxNo())) {
            request.put("buyerTaxNo", command.getBuyerTaxNo());
        }
        if (StrUtil.isNotBlank(command.getBuyerPhone())) {
            request.put("buyerPhone", command.getBuyerPhone());
        }
        if (StrUtil.isNotBlank(command.getBuyerEmail())) {
            request.put("buyerEmail", command.getBuyerEmail());
        }

        // 备注
        if (StrUtil.isNotBlank(command.getRemark())) {
            request.put("remark", command.getRemark());
        }

        // 含税标识（默认含税）
        request.put("priceTaxMark", "1");

        // 商品明细
        List<Map<String, Object>> detailList = new ArrayList<>();
        if (command.getItems() != null) {
            for (InvoiceIssueCommand.InvoiceItem item : command.getItems()) {
                Map<String, Object> detail = new HashMap<>();
                detail.put("goodsName", item.getGoodsName());

                // 税收分类编码（19位）- 可选
                if (StrUtil.isNotBlank(item.getTaxClassifyCode())) {
                    detail.put("goodsCode", item.getTaxClassifyCode());
                }

                // 自定义商品编码（必填，默认"000"）
                String personalCode = "000";
                if (command.getExtra() != null && command.getExtra().get("goodsPersonalCode") != null) {
                    personalCode = command.getExtra().get("goodsPersonalCode").toString();
                }
                detail.put("goodsPersonalCode", personalCode);

                // 数量（必填）
                if (item.getQuantity() != null) {
                    detail.put("goodsQuantity", item.getQuantity().toString());
                }

                // 单价（必填）- priceTaxMark=1时为含税单价
                if (item.getUnitPrice() != null) {
                    // 含税单价 = 不含税单价 * (1 + 税率)
                    // 系统中 unitPrice 已是含税单价（当 quantity=1 时等于总金额）
                    detail.put("goodsPrice", item.getUnitPrice().toString());
                }

                // 税率（必填）- 小数格式如0.06表示6%
                if (item.getTaxRate() != null) {
                    detail.put("goodsTaxRate", item.getTaxRate().toString());
                }

                // 注意：百望青云接口不需要以下字段，移除避免格式错误
                // - goodsAmount, goodsTaxAmount, goodsUnit

                detailList.add(detail);
            }
        }
        request.put("invoiceDetailList", detailList);

        return request;
    }

    /**
     * 解析开票响应
     */
    private InvoiceResult parseIssueResponse(Map<String, Object> response) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setRawData(response);

        // 发票号码
        if (response.get("invoiceNo") != null) {
            result.setInvoiceNo(response.get("invoiceNo").toString());
        }

        // 发票日期
        if (response.get("invoiceDate") != null) {
            result.setInvoiceDate(response.get("invoiceDate").toString());
        }

        // 发票金额
        if (response.get("totalAmount") != null) {
            try {
                result.setInvoiceAmount(new BigDecimal(response.get("totalAmount").toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        // PDF地址
        if (response.get("pdfUrl") != null) {
            result.setPdfUrl(response.get("pdfUrl").toString());
        }

        // 电子发票号码
        if (response.get("elecInvoiceNumber") != null) {
            result.setElecInvoiceNumber(response.get("elecInvoiceNumber").toString());
        }

        // 平台请求ID
        if (response.get("requestId") != null) {
            result.setPlatformRequestId(response.get("requestId").toString());
        }

        log.info("百望青云开票成功 - 发票号码: {}, 电子发票号码: {}",
                result.getInvoiceNo(), result.getElecInvoiceNumber());

        return result;
    }

    /**
     * 解析查询响应
     */
    private InvoiceResult parseQueryResponse(Map<String, Object> response) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setRawData(response);

        // 发票号码
        if (response.get("invoiceNo") != null) {
            result.setInvoiceNo(response.get("invoiceNo").toString());
        }

        // 发票日期
        if (response.get("invoiceDate") != null) {
            result.setInvoiceDate(response.get("invoiceDate").toString());
        }

        // 发票金额
        if (response.get("totalAmount") != null) {
            try {
                result.setInvoiceAmount(new BigDecimal(response.get("totalAmount").toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        // PDF地址
        if (response.get("pdfUrl") != null) {
            result.setPdfUrl(response.get("pdfUrl").toString());
        }

        // 二维码
        if (response.get("qrCode") != null) {
            result.setQrCode(response.get("qrCode").toString());
        }

        // 电子发票号码
        if (response.get("elecInvoiceNumber") != null) {
            result.setElecInvoiceNumber(response.get("elecInvoiceNumber").toString());
        }

        // 发票状态
        if (response.get("invoiceStatus") != null) {
            result.setPlatformRequestId("status:" + response.get("invoiceStatus"));
        }

        return result;
    }
}
