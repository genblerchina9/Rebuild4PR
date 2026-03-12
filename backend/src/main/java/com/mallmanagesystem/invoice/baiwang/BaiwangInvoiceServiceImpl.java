package com.mallmanagesystem.invoice.baiwang;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson.JSON;
import com.mallmanagesystem.invoice.InvoicePlatformService;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 百旺开票服务实现
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
@Slf4j
@Service
public class BaiwangInvoiceServiceImpl implements InvoicePlatformService {

    private final BaiwangHttpClient httpClient;

    public BaiwangInvoiceServiceImpl(BaiwangHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public String getPlatformCode() {
        return "BAIWANG";
    }

    @Override
    public InvoiceResult issue(InvoiceIssueCommand command) {
        try {
            // 构造请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("invoiceType", command.getInvoiceType());
            requestBody.put("titleType", command.getTitleType());
            requestBody.put("buyerName", command.getBuyerName());
            requestBody.put("buyerTaxNo", command.getBuyerTaxNo());
            requestBody.put("buyerPhone", command.getBuyerPhone());
            requestBody.put("buyerEmail", command.getBuyerEmail());
            requestBody.put("totalAmount", command.getTotalAmount());
            requestBody.put("deliverType", command.getDeliverType().split(","));
            requestBody.put("billNo", command.getBillNo());
            requestBody.put("remark", command.getRemark());

            // 构造商品明细
            requestBody.put("detailList", command.getItems());

            String requestBodyStr = JSONUtil.toJsonStr(requestBody);

            // 调用百旺接口
            Map<String, Object> response = httpClient.postForObject("/v3/invoice/issue", requestBodyStr, Map.class);
            String invoiceNo = (String) response.get("invoiceNo");
            String platformRequestId = (String) response.get("requestId");

            // 构造响应结果
            InvoiceResult result = InvoiceResult.success(invoiceNo, platformRequestId);
            result.setRawData(response);
            result.setInvoiceDate((String) response.get("invoiceDate"));
            result.setInvoiceAmount((BigDecimal) response.get("invoiceAmount"));
            result.setPdfUrl((String) response.get("pdfUrl"));
            result.setQrCode((String) response.get("qrCode"));

            return result;

        } catch (Exception e) {
            log.error("开具发票失败 - 业务单号: {}, 错误: {}", command.getBillNo(), e.getMessage(), e);
            return InvoiceResult.failed("INVOICE_ISSUE_FAILED", "开具发票失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult redFlush(RedFlushCommand command) {
        try {
            // 构造请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("originalInvoiceNo", command.getOriginalInvoiceNo());
            requestBody.put("reason", command.getReason());
            requestBody.put("billNo", command.getBillNo());

            String requestBodyStr = JSONUtil.toJsonStr(requestBody);

            // 调用百旺接口
            Map<String, Object> response = httpClient.postForObject("/v3/invoice/redFlush", requestBodyStr, Map.class);
            String invoiceNo = (String) response.get("invoiceNo");
            String platformRequestId = (String) response.get("requestId");

            // 构造响应结果
            InvoiceResult result = InvoiceResult.success(invoiceNo, platformRequestId);
            result.setRawData(response);
            result.setInvoiceDate((String) response.get("invoiceDate"));
            result.setInvoiceAmount((BigDecimal) response.get("invoiceAmount"));

            return result;

        } catch (Exception e) {
            log.error("红冲发票失败 - 原发票号码: {}, 错误: {}", command.getOriginalInvoiceNo(), e.getMessage(), e);
            return InvoiceResult.failed("RED_FLUSH_FAILED", "红冲发票失败: " + e.getMessage());
        }
    }

    @Override
    public InvoiceResult query(String billNo, String invoiceNo, String queryType) {
        try {
            // 构造查询参数
            Map<String, Object> params = new HashMap<>();
            params.put("billNo", billNo);
            params.put("invoiceNo", invoiceNo);
            params.put("queryType", queryType);

            // 调用百旺接口
            Map<String, Object> response = httpClient.getForObject("/v3/invoice/query", params, Map.class);
            String foundInvoiceNo = (String) response.get("invoiceNo");
            String platformRequestId = (String) response.get("requestId");

            // 构造响应结果
            InvoiceResult result = InvoiceResult.success(foundInvoiceNo, platformRequestId);
            result.setRawData(response);
            result.setInvoiceDate((String) response.get("invoiceDate"));
            result.setInvoiceAmount((BigDecimal) response.get("invoiceAmount"));
            result.setPdfUrl((String) response.get("pdfUrl"));
            result.setQrCode((String) response.get("qrCode"));

            return result;

        } catch (Exception e) {
            log.error("查询发票失败 - 业务单号: {}, 发票号码: {}, 错误: {}", billNo, invoiceNo, e.getMessage(), e);
            return InvoiceResult.failed("QUERY_FAILED", "查询发票失败: " + e.getMessage());
        }
    }

    @Override
    public void deliver(DeliverCommand command) {
        try {
            // 构造请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("invoiceNo", command.getInvoiceNo());
            requestBody.put("deliverType", command.getDeliverType());

            // 根据交付方式添加相应参数
            if ("2".equals(command.getDeliverType())) {
                // 邮箱交付
                requestBody.put("buyerEmail", command.getBuyerEmail());
            } else if ("1".equals(command.getDeliverType())) {
                // 微信卡包交付
                requestBody.put("buyerOpenId", command.getBuyerOpenId());
            }

            String requestBodyStr = JSONUtil.toJsonStr(requestBody);

            // 调用百旺接口
            Map<String, Object> response = httpClient.postForObject("/v3/invoice/deliver", requestBodyStr, Map.class);
            String platformRequestId = (String) response.get("requestId");

            log.info("补推发票成功 - 发票号码: {}, 请求ID: {}", command.getInvoiceNo(), platformRequestId);

        } catch (Exception e) {
            log.error("补推发票失败 - 发票号码: {}, 错误: {}", command.getInvoiceNo(), e.getMessage(), e);
            throw new RuntimeException("补推发票失败: " + e.getMessage(), e);
        }
    }
}