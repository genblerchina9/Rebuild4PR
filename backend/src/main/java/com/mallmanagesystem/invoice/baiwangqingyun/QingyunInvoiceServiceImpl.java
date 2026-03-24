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
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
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

            // 百望青云查询接口参数要求：
            // - serialNos: List<String> 请求流水号列表（注意是复数，列表格式）
            // - orderNos: List<String> 订单号列表
            // - invoiceNo: 发票号码（单个）
            if (StrUtil.isNotBlank(billNo)) {
                request.put("serialNos", Collections.singletonList(billNo));
            }
            if (StrUtil.isNotBlank(invoiceNo)) {
                request.put("invoiceNo", invoiceNo);
            }

            // 调用接口 - 百望青云查询接口返回的是数组，需要特殊处理
            String responseStr = httpClient.postRaw("/qing-yun/invoice/query", request);
            log.info("百望青云查询响应: {}", responseStr);

            // 解析数组响应
            com.alibaba.fastjson.JSONArray responseArray = JSON.parseArray(responseStr);
            if (responseArray == null || responseArray.isEmpty()) {
                return InvoiceResult.failed("NO_DATA", "查询结果为空");
            }

            // 取第一个结果
            Map<String, Object> responseMap = responseArray.getObject(0, Map.class);
            return parseQueryResponse(responseMap);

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
    public InvoiceResult queryDetail(String serialNo) {
        // 百望青云用流水号查询，直接调用 query 方法
        return query(serialNo, null, "1");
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
     * 完全匹配官方文档中的开票报文样例结构（已在演示环境验证）
     */
    private Map<String, Object> convertToQingyunRequest(InvoiceIssueCommand command) {
        Map<String, Object> request = new HashMap<>();

        // 订单信息
        request.put("orderNo", command.getBillNo());
        request.put("orderDateTime", LocalDateTime.now().format(DATE_TIME_FORMATTER));

        // 销方税号
        String taxNo = httpClient.getDefaultTaxNo();
        request.put("taxNo", taxNo);

        // 开票类型
        request.put("invoiceType", "1"); // 1=蓝票
        request.put("invoiceTypeCode", "02"); // 02=数电普票

        // 含税标识（不含税）
        request.put("priceTaxMark", "0");

        // 开票员、复核人、收款人
        request.put("drawer", "开票员");
        request.put("checker", "复核员");
        request.put("payee", "收款员");

        // 销方信息
        request.put("sellerBankName", "银行");
        request.put("sellerBankNumber", "");
        request.put("sellerAddress", "地址");
        request.put("sellerPhone", "");

        // 购方信息
        request.put("buyerName", command.getBuyerName());

        // 购方税号（百望青云支持15位税号和18位统一社会信用代码）
        String buyerTaxNo = command.getBuyerTaxNo();
        if (StrUtil.isNotBlank(buyerTaxNo)) {
            // 去除空格和特殊字符
            buyerTaxNo = buyerTaxNo.trim().toUpperCase();
            // 税号长度通常为15位或18位，允许15-20位范围
            if (buyerTaxNo.length() >= 15 && buyerTaxNo.length() <= 20) {
                request.put("buyerTaxNo", buyerTaxNo);
                log.info("购方税号: {}", buyerTaxNo);
            } else {
                log.warn("购方税号长度异常: {} (长度:{})", buyerTaxNo, buyerTaxNo.length());
                // 仍然尝试发送，让百望后端校验
                request.put("buyerTaxNo", buyerTaxNo);
            }
        }

        // 购方地址电话（如果提供）
        if (StrUtil.isNotBlank(command.getBuyerAddress())) {
            request.put("buyerAddress", command.getBuyerAddress());
        }
        if (StrUtil.isNotBlank(command.getBuyerPhone())) {
            request.put("buyerPhone", command.getBuyerPhone());
        }
        if (StrUtil.isNotBlank(command.getBuyerBankName())) {
            request.put("buyerBankName", command.getBuyerBankName());
        }
        if (StrUtil.isNotBlank(command.getBuyerBankAccount())) {
            request.put("buyerBankNumber", command.getBuyerBankAccount());
        }

        // 商品明细
        List<Map<String, Object>> detailList = new ArrayList<>();
        if (command.getItems() != null) {
            for (InvoiceIssueCommand.InvoiceItem item : command.getItems()) {
                Map<String, Object> detail = new HashMap<>();
                detail.put("goodsName", item.getGoodsName());

                // 税收分类编码
                String taxClassifyCode = item.getTaxClassifyCode();
                if (StrUtil.isBlank(taxClassifyCode) && command.getExtra() != null
                        && command.getExtra().get("goodsPersonalCode") != null) {
                    taxClassifyCode = command.getExtra().get("goodsPersonalCode").toString();
                }
                if (StrUtil.isBlank(taxClassifyCode)) {
                    taxClassifyCode = "000";
                }
                // 补足到19位
                if (taxClassifyCode.length() < 19) {
                    taxClassifyCode = String.format("%-19s", taxClassifyCode).replace(' ', '0');
                }
                detail.put("goodsPersonalCode", taxClassifyCode);

                // goodsCode：税收分类编码的完整版
                detail.put("goodsCode", taxClassifyCode);

                // 数量
                if (item.getQuantity() != null) {
                    detail.put("goodsQuantity", item.getQuantity().toString());
                }

                // 单价（不含税）和含税总金额
                // mf.actualAmount = 含税单价，mf.taxRate = 税率
                // goodsPrice = 不含税单价（mf.actualAmount / (1 + taxRate)）
                // 不发送 goodsTotalPriceTax，让百望后端从 goodsPrice × (1 + taxRate) 自动计算
                if (item.getUnitPrice() != null) {
                    BigDecimal taxRate = item.getTaxRate();
                    if (taxRate != null && taxRate.compareTo(BigDecimal.ZERO) > 0) {
                        BigDecimal exTaxPrice = item.getUnitPrice().divide(
                            BigDecimal.ONE.add(taxRate), 2, RoundingMode.HALF_UP);
                        detail.put("goodsPrice", exTaxPrice.setScale(2, RoundingMode.HALF_UP).toString());
                    } else {
                        detail.put("goodsPrice", item.getUnitPrice().setScale(2, RoundingMode.HALF_UP).toString());
                    }
                }

                // 税率
                if (item.getTaxRate() != null) {
                    detail.put("goodsTaxRate", item.getTaxRate().setScale(2, RoundingMode.HALF_UP).toString());
                }

                // 单位
                if (StrUtil.isNotBlank(item.getUnit())) {
                    detail.put("goodsUnit", item.getUnit());
                }

                detailList.add(detail);
            }
        }
        request.put("invoiceDetailList", detailList);

        // 不发送 invoiceTotalPriceTax，让百望后端自动汇总计算
        // 官方示例中也没有此字段，后端从商品明细自动计算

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

        // 平台请求ID（百望青云返回的是 serialNo）
        if (response.get("serialNo") != null) {
            result.setPlatformRequestId(response.get("serialNo").toString());
        }
        // 兼容旧版：也检查 requestId
        if (response.get("requestId") != null) {
            result.setPlatformRequestId(response.get("requestId").toString());
        }

        log.info("百望青云开票成功 - 发票号码: {}, 电子发票号码: {}",
                result.getInvoiceNo(), result.getElecInvoiceNumber());

        return result;
    }

    /**
     * 解析查询响应
     * 百望青云字段映射：
     * - invoiceTime → invoiceDate (开票日期)
     * - invoiceTotalPriceTax → invoiceAmount (含税金额)
     * - digitInvoiceNo → elecInvoiceNumber (数电票号码)
     * - status → 状态码 ("01"=开票完成)
     * - pdfUrl/ofdUrl/xmlUrl → 文件地址
     */
    private InvoiceResult parseQueryResponse(Map<String, Object> response) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setRawData(response);

        // 发票号码
        if (response.get("invoiceNo") != null) {
            result.setInvoiceNo(response.get("invoiceNo").toString());
        }

        // 发票日期 - 百望青云用 invoiceTime
        if (response.get("invoiceTime") != null) {
            result.setInvoiceDate(response.get("invoiceTime").toString());
        }

        // 发票金额 - 百望青云用 invoiceTotalPriceTax (含税金额)
        if (response.get("invoiceTotalPriceTax") != null) {
            try {
                result.setInvoiceAmount(new BigDecimal(response.get("invoiceTotalPriceTax").toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        // PDF地址
        if (response.get("pdfUrl") != null) {
            result.setPdfUrl(response.get("pdfUrl").toString());
        }

        // OFD地址
        if (response.get("ofdUrl") != null) {
            result.setOfdUrl(response.get("ofdUrl").toString());
        }

        // XML地址
        if (response.get("xmlUrl") != null) {
            result.setXmlUrl(response.get("xmlUrl").toString());
        }

        // 二维码
        if (response.get("qrCode") != null) {
            result.setQrCode(response.get("qrCode").toString());
        }

        // 电子发票号码 - 百望青云用 digitInvoiceNo
        if (response.get("digitInvoiceNo") != null) {
            result.setElecInvoiceNumber(response.get("digitInvoiceNo").toString());
        }

        // 发票状态 - 百望青云用 status ("01"=开票完成)
        if (response.get("status") != null) {
            String status = response.get("status").toString();
            result.setInvoiceStatus(status);
            log.info("百望青云发票状态: {} ({})", status, response.get("statusMessage"));
        }

        return result;
    }

    // ==================== 私有工具方法 ====================

    /**
     * 验证统一社会信用代码（USCC）是否有效
     * <p>
     * USCC 格式：18位，第18位为校验位
     * 校验算法：加权求和后模31运算
     * </p>
     */
    private boolean isValidUscc(String code) {
        if (code == null || code.length() != 18) {
            return false;
        }
        // 校验位对照表
        String checkChars = "0123456789ABCDEFGHJKLMNPQRTUWXY";
        int[] weights = {1, 3, 9, 27, 19, 26, 16, 17, 20, 29, 25, 13, 8, 18, 10, 30, 28};
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            char c = Character.toUpperCase(code.charAt(i));
            int digit;
            if (c >= '0' && c <= '9') {
                digit = c - '0';
            } else if (c >= 'A' && c <= 'Y') {
                digit = c - 'A' + 10;
            } else {
                return false; // 无效字符
            }
            sum += digit * weights[i];
        }
        int check = (32 - (sum % 31)) % 31;
        return checkChars.charAt(check) == Character.toUpperCase(code.charAt(17));
    }
}
