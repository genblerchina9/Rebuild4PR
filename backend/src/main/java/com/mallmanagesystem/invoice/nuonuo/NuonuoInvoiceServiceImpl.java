package com.mallmanagesystem.invoice.nuonuo;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.mallmanagesystem.invoice.InvoicePlatformService;
import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 航信诺诺开票服务实现
 * <p>
 * 实现 InvoicePlatformService 接口，封装诺诺 5 个核心接口：
 * 1. requestBillingNew  - 发票开具
 * 2. queryInvoiceResult - 发票详情查询
 * 3. fastInvoiceRed     - 发票快捷冲红（内部自动串联红字确认单）
 * 4. saveInvoiceRedConfirm  - 红字确认单申请（冲红内部调用）
 * 5. queryInvoiceRedConfirm - 红字确认单查询（冲红内部调用）
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-13
 */
@Slf4j
@Service
public class NuonuoInvoiceServiceImpl implements InvoicePlatformService {

    // 诺诺接口方法名常量
    private static final String METHOD_ISSUE        = "nuonuo.OpeMplatform.requestBillingNew";
    private static final String METHOD_QUERY        = "nuonuo.OpeMplatform.queryInvoiceResult";
    private static final String METHOD_FAST_RED     = "nuonuo.OpeMplatform.fastInvoiceRed";
    private static final String METHOD_RED_CONFIRM  = "nuonuo.OpeMplatform.saveInvoiceRedConfirm";
    private static final String METHOD_QUERY_CONFIRM = "nuonuo.OpeMplatform.queryInvoiceRedConfirm";

    // 诺诺开票完成状态
    private static final String STATUS_DONE = "2";
    // 红字确认单无需确认状态
    private static final String CONFIRM_NO_NEED = "01";
    // 红字确认单双方已确认状态
    private static final String CONFIRM_DONE = "04";

    private final NuonuoHttpClient httpClient;

    @Value("${nuonuo.invoice.default-tax-num:}")
    private String defaultTaxNum;

    @Value("${nuonuo.invoice.saler-name:}")
    private String defaultSalerName;

    @Value("${nuonuo.invoice.saler-address:}")
    private String defaultSalerAddress;

    @Value("${nuonuo.invoice.saler-tel:}")
    private String defaultSalerTel;

    @Value("${nuonuo.invoice.saler-account:}")
    private String defaultSalerAccount;

    @Value("${nuonuo.invoice.clerk:}")
    private String defaultClerk;

    @Value("${nuonuo.invoice.payee:}")
    private String defaultPayee;

    @Value("${nuonuo.invoice.checker:}")
    private String defaultChecker;

    /** 全电发票分机号（数电票使用） */
    @Value("${nuonuo.invoice.extension-num-elec:923}")
    private String extensionNumElec;

    /** 普票/专票分机号 */
    @Value("${nuonuo.invoice.extension-num-regular:888}")
    private String extensionNumRegular;

    public NuonuoInvoiceServiceImpl(NuonuoHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public String getPlatformCode() {
        return "NUONUO";
    }

    // =====================================================================
    // 一、发票开具
    // =====================================================================

    @Override
    public InvoiceResult issue(InvoiceIssueCommand command) {
        try {
            JSONObject order = buildIssueOrder(command);
            // 打印关键推送参数，便于排查邮件发送问题
            log.info("诺诺开票请求 - 推送参数: email={}, pushMode={}, deliverType={}",
                    order.getString("email"), order.getString("pushMode"), command.getDeliverType());
            JSONObject result = httpClient.call(METHOD_ISSUE, order);

            String serialNo = result.getString("invoiceSerialNum");
            log.info("诺诺开票提交成功 billNo={}, serialNo={}", command.getBillNo(), serialNo);

            // 诺诺开票是异步的，等待几秒后查询完整票面信息
            InvoiceResult invoiceResult = new InvoiceResult();
            invoiceResult.setSerialNo(serialNo);
            invoiceResult.setPlatformRequestId(serialNo);

            // 等待3秒后查询（诺诺异步处理通常需要1-3秒）
            try {
                Thread.sleep(3000);
                InvoiceResult queryResult = queryBySerialNo(serialNo);
                log.info("查询发票结果: success={}, invoiceNo={}, serialNo={}, errorMsg={}",
                        queryResult.isSuccess(), queryResult.getInvoiceNo(), queryResult.getSerialNo(), queryResult.getErrorMessage());
                if (queryResult.isSuccess() && queryResult.getInvoiceNo() != null) {
                    // 查询成功，合并数据
                    invoiceResult.setInvoiceNo(queryResult.getInvoiceNo());
                    invoiceResult.setElecInvoiceNumber(queryResult.getElecInvoiceNumber());
                    invoiceResult.setInvoiceCode(queryResult.getInvoiceCode());
                    invoiceResult.setInvoiceSerialNo(queryResult.getInvoiceSerialNo());
                    invoiceResult.setInvoiceDate(queryResult.getInvoiceDate());
                    invoiceResult.setPdfUrl(queryResult.getPdfUrl());
                    invoiceResult.setOfdUrl(queryResult.getOfdUrl());
                    invoiceResult.setInvoiceAmount(queryResult.getInvoiceAmount());
                    invoiceResult.setExTaxAmount(queryResult.getExTaxAmount());
                    invoiceResult.setTaxAmount(queryResult.getTaxAmount());
                    invoiceResult.setQrCode(queryResult.getQrCode());
                    invoiceResult.setSuccess(true);  // ← 关键：标记为成功
                    log.info("诺诺开票完成，已获取完整票面信息: invoiceNo={}", queryResult.getInvoiceNo());
                } else {
                    // 查询未完成，返回处理中状态
                    invoiceResult.setSuccess(true);
                    log.info("诺诺开票提交成功，票面信息处理中 serialNo={}", serialNo);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("延迟查询被中断 serialNo={}", serialNo);
                // 提交成功，查询被中断，仍返回成功状态
                invoiceResult.setSuccess(true);
            }
            return invoiceResult;

        } catch (NuonuoApiException e) {
            log.warn("诺诺开票失败 billNo={}, code={}, msg={}", command.getBillNo(), e.getErrorCode(), e.getMessage());
            return InvoiceResult.failed(e.getErrorCode(), "[" + e.getErrorCode() + "] " + e.getMessage());
        } catch (Exception e) {
            log.error("诺诺开票异常 billNo={}", command.getBillNo(), e);
            return InvoiceResult.failed("ISSUE_ERROR", "开票失败: " + e.getMessage());
        }
    }

    /**
     * 组装诺诺开票私有参数
     * 参考文档：诺诺开放平台诺税通saas请求开具发票接口对接文档【外部用】.pdf
     */
    private JSONObject buildIssueOrder(InvoiceIssueCommand command) {
        JSONObject order = new JSONObject();

        // ========== 基础信息 ==========
        order.put("orderNo",     command.getBillNo());
        order.put("invoiceDate", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        order.put("invoiceType", "1");  // 1=蓝票

        // ========== 官方示例建议的默认字段 ==========
        order.put("listFlag", "0");              // 清单标志：0=非清单（默认）
        order.put("naturalPersonFlag", "0");     // 购买方自然人标志：0=否（默认）
        order.put("showCheckerType", "0");       // 是否展示收款人和复核人：0=不显示（默认）
        order.put("showBankAccountType", "0");   // 是否显示银行账号：0=都不显示（默认）

        // ========== 销方信息 ==========
        order.put("salerTaxNum", defaultTaxNum);
        if (StrUtil.isNotBlank(defaultSalerName)) {
            order.put("salerName", defaultSalerName);
        }
        if (StrUtil.isNotBlank(defaultSalerAddress)) {
            order.put("salerAddress", defaultSalerAddress);
        }
        if (StrUtil.isNotBlank(defaultSalerTel)) {
            order.put("salerTel", defaultSalerTel);
        }
        if (StrUtil.isNotBlank(defaultSalerAccount)) {
            order.put("salerAccount", defaultSalerAccount);
        }

        // 分机号：全电票用 extensionNumElec（923），普票/专票用 extensionNumRegular（888）
        String invoiceType = command.getInvoiceType();
        String extNum = ("1".equals(invoiceType) || "2".equals(invoiceType))
                ? extensionNumElec : extensionNumRegular;
        order.put("extensionNumber", extNum);

        // ========== 购方信息 ==========
        order.put("buyerName", command.getBuyerName());
        if (StrUtil.isNotBlank(command.getBuyerTaxNo())) {
            order.put("buyerTaxNum", command.getBuyerTaxNo());
        }
        if (StrUtil.isNotBlank(command.getBuyerPhone())) {
            order.put("buyerPhone", command.getBuyerPhone());
        }
        if (StrUtil.isNotBlank(command.getBuyerEmail())) {
            order.put("email", command.getBuyerEmail());
        }

        // ========== 推送方式 ==========
        // pushMode: -1=不推送, 0=邮箱, 1=手机短信(需购买短信包), 2=邮箱+短信
        // 邮箱推送免费，短信需额外购买短信包
        String deliverType = command.getDeliverType();
        if ("2".equals(deliverType)) {
            // 邮箱交付：诺诺自动发邮件（免费）
            order.put("pushMode", "0");
        } else {
            // 微信卡包或其他：诺诺不推送，由小程序自己对接微信卡包
            order.put("pushMode", "-1");
        }

        // ========== 备注和其他 ==========
        if (StrUtil.isNotBlank(command.getRemark())) {
            order.put("remark", command.getRemark());
        }

        // ========== 开票人/收款人/复核人 ==========
        if (StrUtil.isNotBlank(defaultClerk)) {
            order.put("clerk", defaultClerk);
        }
        if (StrUtil.isNotBlank(defaultPayee)) {
            order.put("payee", defaultPayee);
        }
        if (StrUtil.isNotBlank(defaultChecker)) {
            order.put("checker", defaultChecker);
        }

        // ========== 商品明细 ==========
        JSONArray details = new JSONArray();
        if (command.getItems() != null) {
            for (InvoiceIssueCommand.InvoiceItem item : command.getItems()) {
                JSONObject detail = new JSONObject();

                // 商品基础信息
                detail.put("goodsName", item.getGoodsName());
                // 诺诺数电票：使用11位基础税收分类编码，自动补零到19位
                // 关键：必须使用真正的末级编码（如30405020204），不能使用汇总项（如304050202）
                String code = item.getTaxClassifyCode() != null ? item.getTaxClassifyCode() : "30405020204";
                // 确保编码是纯数字
                Pattern nonDigitPattern = Pattern.compile("[^0-9]");
                code = nonDigitPattern.matcher(code).replaceAll("");
                // 自动补零到19位发送给诺诺（诺诺会自动识别前11位为基础编码）
                if (code.length() < 19) {
                    code = code + "00000000000000000000".substring(0, 19 - code.length());
                } else if (code.length() > 19) {
                    code = code.substring(0, 19);
                }
                detail.put("goodsCode", code);
                detail.put("goodsCodeFlag", "0"); // 0=税收分类编码模式
                log.info("诺诺开票明细：goodsName={}, goodsCode={}, goodsCodeFlag=0, baseCode={}",
                        item.getGoodsName(), code, item.getTaxClassifyCode());
                detail.put("unit", StrUtil.blankToDefault(item.getUnit(), "月"));

                // 单价含税标志（必填）：0=不含税, 1=含税
                // 我们传入的 amount 是含税金额，所以 price 如果有值也视为含税
                detail.put("withTaxFlag", "1");

                // 数量和单价（都是字符串）
                detail.put("num", item.getQuantity() != null ? item.getQuantity().toPlainString() : "1");
                detail.put("price", item.getUnitPrice() != null ? item.getUnitPrice().toPlainString() : "");

                // 税率（必填，字符串）
                detail.put("taxRate", item.getTaxRate() != null ? item.getTaxRate().toPlainString() : "0.09");

                // 金额计算
                BigDecimal taxRate = item.getTaxRate() != null ? item.getTaxRate() : new BigDecimal("0.09");
                BigDecimal amount = item.getAmount() != null ? item.getAmount() : BigDecimal.ZERO;

                // 含税金额 / (1 + 税率) = 不含税金额
                BigDecimal taxExcl = amount.divide(BigDecimal.ONE.add(taxRate), 2, RoundingMode.HALF_UP);
                // 含税金额 - 不含税金额 = 税额
                BigDecimal taxVal = amount.subtract(taxExcl);

                // 不含税金额、税额、含税金额（都是字符串，精确到2位小数）
                detail.put("taxExcludedAmount", taxExcl.toPlainString());
                detail.put("tax", taxVal.toPlainString());                    // PDF文档字段名是 tax
                detail.put("taxIncludedAmount", amount.toPlainString());      // 含税金额

                // 发票行性质：0=正常行（默认）
                detail.put("invoiceLineProperty", "0");

                // 优惠政策标识：0=不使用（默认）
                detail.put("favouredPolicyFlag", "0");

                // 扣除额：差额征收时填写，非差额征税传"0"
                detail.put("deduction", "0");

                // 零税率标识：空=非零税率，1=免税，2=不征税，3=普通零税率
                detail.put("zeroRateFlag", "");

                details.add(detail);
            }
        }
        order.put("invoiceDetail", details);

        // ========== 价税合计 ==========
        // 诺诺要求 orderAmount（价税合计）必填，否则报"取默认商品时订单总金额不能为空"
        if (command.getTotalAmount() != null) {
            order.put("orderAmount", command.getTotalAmount().toPlainString());
        } else if (!details.isEmpty()) {
            // 兜底：从明细合计推算
            BigDecimal total = BigDecimal.ZERO;
            for (int i = 0; i < details.size(); i++) {
                JSONObject d = details.getJSONObject(i);
                String amt = d.getString("taxIncludedAmount");
                if (amt != null) {
                    total = total.add(new BigDecimal(amt));
                }
            }
            order.put("orderAmount", total.toPlainString());
        }

        // ========== 发票种类 ==========
        // p=普通发票(电票), c=普通发票(纸票), s=专用发票, bs=数电专票(电子), pc=数电普票(电子)
        // 默认使用数电普票
        if ("1".equals(invoiceType)) {
            order.put("invoiceLine", "pc");  // 数电普票(电子)
        } else if ("2".equals(invoiceType)) {
            order.put("invoiceLine", "bs");  // 数电专票(电子)
        } else {
            order.put("invoiceLine", "p");   // 普通发票(电票)
        }

        return order;
    }

    // =====================================================================
    // 二、发票查询
    // =====================================================================

    @Override
    public InvoiceResult query(String billNo, String invoiceNo, String queryType) {
        // 按业务单号查询
        return queryByOrderNo(billNo);
    }

    @Override
    public InvoiceResult queryDetail(String serialNo) {
        return queryBySerialNo(serialNo);
    }

    /**
     * 按流水号查询
     */
    private InvoiceResult queryBySerialNo(String serialNo) {
        try {
            JSONObject body = new JSONObject();
            JSONArray serialNos = new JSONArray();
            serialNos.add(serialNo);
            body.put("serialNos",            serialNos);
            body.put("isOfferInvoiceDetail", "0");

            JSONArray results = httpClient.callForArray(METHOD_QUERY, body, false);
            if (results == null || results.isEmpty()) {
                InvoiceResult r = new InvoiceResult();
                r.setSuccess(true);
                r.setSerialNo(serialNo);
                r.setPlatformRequestId(serialNo);
                return r;
            }
            return parseQueryResult(results.getJSONObject(0));
        } catch (NuonuoApiException e) {
            if ("E9500".equals(e.getErrorCode())) {
                InvoiceResult r = new InvoiceResult();
                r.setSuccess(true);
                r.setSerialNo(serialNo);
                r.setPlatformRequestId(serialNo);
                return r;
            }
            return InvoiceResult.failed(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            log.error("诺诺查询发票失败 serialNo={}", serialNo, e);
            return InvoiceResult.failed("QUERY_ERROR", "查询失败: " + e.getMessage());
        }
    }

    private InvoiceResult queryByOrderNo(String orderNo) {
        try {
            JSONObject body = new JSONObject();
            JSONArray orderNos = new JSONArray();
            orderNos.add(orderNo);
            body.put("orderNos",             orderNos);
            body.put("isOfferInvoiceDetail", "0");

            JSONArray results = httpClient.callForArray(METHOD_QUERY, body, false);
            if (results == null || results.isEmpty()) {
                return InvoiceResult.failed("NOT_FOUND", "未查询到发票记录");
            }
            return parseQueryResult(results.getJSONObject(0));
        } catch (NuonuoApiException e) {
            return InvoiceResult.failed(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            log.error("诺诺查询发票失败 orderNo={}", orderNo, e);
            return InvoiceResult.failed("QUERY_ERROR", "查询失败: " + e.getMessage());
        }
    }

    /**
     * 解析诺诺查询响应
     */
    private InvoiceResult parseQueryResult(JSONObject result) {
        InvoiceResult invoiceResult = new InvoiceResult();
        invoiceResult.setSuccess(true);
        invoiceResult.setSerialNo(result.getString("serialNo"));
        invoiceResult.setPlatformRequestId(result.getString("serialNo"));

        String status = result.getString("status");
        log.info("解析诺诺响应: status={}, invoiceNo={}, serialNo={}",
                status, result.getString("invoiceNo"), result.getString("serialNo"));

        // 打印原始响应中的所有URL字段，便于调试OFD/XML字段名
        log.info("诺诺返回的URL字段 - pdfUrl: {}, ofdUrl: {}, xmlUrl: {}, ofd: {}, xml: {}, ofdFileUrl: {}, xmlFileUrl: {}",
                result.getString("pdfUrl"),
                result.getString("ofdUrl"),
                result.getString("xmlUrl"),
                result.getString("ofd"),
                result.getString("xml"),
                result.getString("ofdFileUrl"),
                result.getString("xmlFileUrl"));

        if (STATUS_DONE.equals(status)) {
            // 开票完成，填充票面信息
            invoiceResult.setInvoiceNo(result.getString("invoiceNo"));
            invoiceResult.setElecInvoiceNumber(result.getString("allElectronicInvoiceNumber"));
            invoiceResult.setInvoiceCode(result.getString("invoiceCode"));
            invoiceResult.setInvoiceSerialNo(result.getString("invoiceSerialNum"));
            invoiceResult.setPdfUrl(result.getString("pdfUrl"));
            invoiceResult.setOfdUrl(result.getString("ofdUrl"));
            invoiceResult.setXmlUrl(result.getString("xmlUrl"));  // XML文件地址
            // 发票日期（诺诺返回Unix时间戳，需要转换）
            Object invoiceDateObj = result.get("invoiceDate");
            if (invoiceDateObj != null) {
                String invoiceDate;
                if (invoiceDateObj instanceof Number) {
                    // Unix时间戳（毫秒），转换为日期时间字符串
                    long timestamp = ((Number) invoiceDateObj).longValue();
                    invoiceDate = LocalDateTime.ofInstant(
                        java.time.Instant.ofEpochMilli(timestamp),
                        java.time.ZoneId.systemDefault()
                    ).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                } else {
                    invoiceDate = invoiceDateObj.toString();
                }
                invoiceResult.setInvoiceDate(invoiceDate);
            }
            // 二维码
            String qrCode = result.getString("qrCode");
            if (StrUtil.isNotBlank(qrCode)) {
                invoiceResult.setQrCode(qrCode);
            }
            // 价税合计
            String orderAmount = result.getString("orderAmount");
            if (StrUtil.isNotBlank(orderAmount)) {
                invoiceResult.setInvoiceAmount(new BigDecimal(orderAmount));
            }
            // 不含税金额
            String sumAmount = result.getString("sumAmount");
            if (StrUtil.isNotBlank(sumAmount)) {
                invoiceResult.setExTaxAmount(new BigDecimal(sumAmount));
            }
            // 税额
            String tax = result.getString("tax");
            if (StrUtil.isNotBlank(tax)) {
                invoiceResult.setTaxAmount(new BigDecimal(tax));
            }
        }

        // 保存原始数据（便于排查）
        java.util.Map<String, Object> raw = new java.util.HashMap<String, Object>();
        raw.put("status",      result.getString("status"));
        raw.put("statusMsg",   result.getString("statusMsg"));
        raw.put("invoiceType", result.getString("invoiceType"));
        raw.put("invoiceKind", result.getString("invoiceKind")); // 如：电子发票(增值税专用发票)
        raw.put("invoiceLine", result.getString("invoiceLine")); // 如：pc/bs
        invoiceResult.setRawData(raw);

        return invoiceResult;
    }

    // =====================================================================
    // 三、发票冲红（两步合一：申请确认单 → 快捷冲红）
    // =====================================================================

    @Override
    public InvoiceResult redFlush(RedFlushCommand command) {
        String billNo = command.getBillNo();
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("【冲红开始】billNo={} invoiceNo={} platformRequestId={}",
                billNo, command.getOriginalInvoiceNo(), command.getPlatformRequestId());

        try {
            // ── Step0：查询原发票详情 ──────────────────────────────────────
            log.info("【Step0】查询原发票详情 platformRequestId={}", command.getPlatformRequestId());
            InvoiceResult queryResult = queryBySerialNo(command.getPlatformRequestId());
            if (!queryResult.isSuccess() || StrUtil.isBlank(queryResult.getInvoiceNo())) {
                log.error("【Step0-失败】查询原发票失败，终止冲红 platformRequestId={}", command.getPlatformRequestId());
                return InvoiceResult.failed("QUERY_FAILED", "查询原发票失败，无法冲红");
            }
            // 用诺诺返回的数据更新 command
            command.setOriginalInvoiceNo(queryResult.getInvoiceNo());
            String elecNo = StrUtil.isNotBlank(queryResult.getElecInvoiceNumber())
                    ? queryResult.getElecInvoiceNumber() : queryResult.getSerialNo();
            command.setElecInvoiceNumber(elecNo);
            if (queryResult.getRawData() != null) {
                String invoiceKind = queryResult.getRawData().get("invoiceKind") != null
                        ? queryResult.getRawData().get("invoiceKind").toString() : "";
                command.setInvoiceType(invoiceKind.contains("专用发票") ? "2" : "1");
            }
            log.info("【Step0-成功】invoiceNo={} elecNo={} invoiceType={}",
                    command.getOriginalInvoiceNo(), elecNo, command.getInvoiceType());

            // ── Step1：申请红字确认单 ──────────────────────────────────────
            log.info("【Step1】申请红字确认单 billNo={} invoiceNo={}", billNo, command.getOriginalInvoiceNo());
            RedConfirmResult confirmResult = applyRedConfirm(command);
            if (StrUtil.isBlank(confirmResult.getBillId())) {
                log.error("【Step1-失败】申请红字确认单成功但 billId 为空，终止冲红 result={}", confirmResult);
                return InvoiceResult.failed("CONFIRM_BILL_ID_EMPTY", "申请红字确认单成功但未返回 billId，请联系诺诺技术支持");
            }
            log.info("【Step1-成功】billId={}（红字确认单申请号）", confirmResult.getBillId());

            // ── Step2：查询确认单，获取 billNo 和 billUuid ──────────────────────────────────────
            log.info("【Step2】查询红字确认单 billId={}", confirmResult.getBillId());
            queryRedConfirmStatus(confirmResult);
            if (StrUtil.isBlank(confirmResult.getBillNo()) || StrUtil.isBlank(confirmResult.getBillUuid())) {
                log.error("【Step2-失败】查询红字确认单成功但 billNo 或 billUuid 为空，终止冲红 result={}", confirmResult);
                return InvoiceResult.failed("CONFIRM_BILL_NO_EMPTY", "查询红字确认单成功但未返回 billNo 或 billUuid，请联系诺诺技术支持");
            }
            log.info("【Step2-成功】billNo={} billUuid={}", confirmResult.getBillNo(), confirmResult.getBillUuid());

            // ── Step3：快捷冲红 ────────────────────────────────────────────
            log.info("【Step3】执行快捷冲红 billNo={} confirmBillNo={}", billNo, confirmResult.getBillNo());
            InvoiceResult result = doFastRedFlush(command, confirmResult);
            if (result.isSuccess()) {
                log.info("【Step3-成功】冲红完成 serialNo={}", result.getSerialNo());
            } else {
                log.error("【Step3-失败】冲红失败 errorCode={} errorMsg={}", result.getErrorCode(), result.getErrorMessage());
            }
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            return result;

        } catch (NuonuoApiException e) {
            log.error("【冲红-API异常】billNo={} code={} msg={}", billNo, e.getErrorCode(), e.getMessage());
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            return InvoiceResult.failed(e.getErrorCode(), e.getMessage());
        } catch (Exception e) {
            log.error("【冲红-系统异常】billNo={} error={}", billNo, e.getMessage(), e);
            log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
            return InvoiceResult.failed("RED_FLUSH_ERROR", "冲红失败: " + e.getMessage());
        }
    }

    /**
     * Step1：申请红字确认单
     */
    private RedConfirmResult applyRedConfirm(RedFlushCommand command) {
        log.info("【Step1-开始】申请红字确认单 billNo={} invoiceNo={} invoiceType={} buyerName={}",
                command.getBillNo(), command.getOriginalInvoiceNo(),
                command.getInvoiceType(), command.getBuyerName());

        JSONObject privateBody = new JSONObject();
        // 蓝票票种：根据发票类型决定，2=数电专票用 bs，其他用 pc
        String blueInvoiceLine = "2".equals(command.getInvoiceType()) ? "bs" : "pc";
        privateBody.put("blueInvoiceLine", blueInvoiceLine);
        log.info("红字确认单 blueInvoiceLine={}, invoiceType={}", blueInvoiceLine, command.getInvoiceType());

        // 添加红票订单号（官方示例传空，部分场景可传唯一单号）
        privateBody.put("orderNo", "");
        // 分机号
        privateBody.put("extensionNumber", extensionNumElec);

        // 申请方身份：0=销方
        privateBody.put("applySource", "0");
        // 冲红原因：2=开票有误（服务类商品不支持"1=销货退回"）
        privateBody.put("redReason", "2");
        privateBody.put("sellerTaxNo", defaultTaxNum);
        // 购方名称（必填参数）
        if (StrUtil.isNotBlank(command.getBuyerName())) {
            privateBody.put("buyerName", command.getBuyerName());
        }
        // 购方税号
        if (StrUtil.isNotBlank(command.getBuyerTaxNo())) {
            privateBody.put("buyerTaxNo", command.getBuyerTaxNo());
        }
        // 原发票号码：blueInvoiceNumber 和 blueElecInvoiceNumber 都传发票号（参考官方和客户示例）
        String invoiceNo = StrUtil.isNotBlank(command.getOriginalInvoiceNo()) ? command.getOriginalInvoiceNo() : "";
        privateBody.put("blueElecInvoiceNumber", invoiceNo);
        privateBody.put("blueInvoiceNumber", invoiceNo);
        privateBody.put("blueInvoiceCode", "");
        log.info("设置原发票号码: blueElecInvoiceNumber={}", command.getOriginalInvoiceNo());

        // 红字确认单申请：包装为 order 字段
        String requestBody = privateBody.toJSONString();
        log.info("========== 诺诺红字确认单请求参数 ==========");
        log.info("请求JSON: {}", requestBody);
        log.info("==========================================");
        JSONObject result = httpClient.call(METHOD_RED_CONFIRM, privateBody, false);
        log.info("【Step1-响应】result={}", result.toJSONString());

        RedConfirmResult confirmResult = new RedConfirmResult();
        // 诺诺返回的 result 是红字确认单申请号（字符串），被包装成 {"value":"xxx"}
        String billId = result.getString("billId");
        if (StrUtil.isBlank(billId) && result.containsKey("value")) {
            billId = result.getString("value");
            log.info("【Step1-解析】billId 从 value 字段获取: {}", billId);
        }
        confirmResult.setBillId(billId);
        log.info("【Step1-解析】billId={}（红字确认单申请号）", confirmResult.getBillId());
        return confirmResult;
    }

    /**
     * Step2：查询红字确认单状态，更新 billNo 和 billUuid
     */
    private void queryRedConfirmStatus(RedConfirmResult confirmResult) {
        String billId = confirmResult.getBillId();
        log.info("【Step2-开始】查询红字确认单 billId={}", billId);

        JSONObject privateBody = new JSONObject();
        privateBody.put("identity", "0"); // 0=销方
        privateBody.put("billId",   billId);  // 用红字确认单申请号查询

        // 红字确认单查询：不包装 order 字段
        JSONObject result = httpClient.call(METHOD_QUERY_CONFIRM, privateBody, false);
        log.info("【Step2-响应】result={}", result.toJSONString());

        // result 可能是对象或数组，取第一条
        if (result.containsKey("list")) {
            JSONArray list = result.getJSONArray("list");
            if (list != null && !list.isEmpty()) {
                JSONObject first = list.getJSONObject(0);
                confirmResult.setBillNo(first.getString("billNo"));
                confirmResult.setBillUuid(first.getString("billUuid"));
                String billStatus = first.getString("billStatus");
                log.info("【Step2-解析】从list取 billNo={} billUuid={} billStatus={}",
                        confirmResult.getBillNo(), confirmResult.getBillUuid(), billStatus);
                return;
            }
        }
        // 直接从 result 中取
        confirmResult.setBillNo(result.getString("billNo"));
        confirmResult.setBillUuid(result.getString("billUuid"));
        log.info("【Step2-解析】直接取 billNo={} billUuid={}",
                confirmResult.getBillNo(), confirmResult.getBillUuid());
    }

    /**
     * Step3：快捷冲红
     */
    private InvoiceResult doFastRedFlush(RedFlushCommand command, RedConfirmResult confirmResult) {
        log.info("========== 诺诺快捷冲红开始 ==========");
        log.info("command.getElecInvoiceNumber() = {}", command.getElecInvoiceNumber());
        log.info("command.getOriginalInvoiceNo() = {}", command.getOriginalInvoiceNo());
        log.info("confirmResult.getBillNo() = {}", confirmResult.getBillNo());
        log.info("confirmResult.getBillUuid() = {}", confirmResult.getBillUuid());

        JSONObject body = new JSONObject();
        // 红票订单号（唯一），以 RED- 前缀区分
        body.put("orderNo",      command.getBillNo());
        body.put("taxNum",       defaultTaxNum);
        body.put("billNo",       confirmResult.getBillNo());
        body.put("invoiceDate",  LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        // 只有当 billUuid 不为空时才传递（诺诺API不接受空字符串）
        if (StrUtil.isNotBlank(confirmResult.getBillUuid())) {
            body.put("billUuid",   confirmResult.getBillUuid());
        }
        if (StrUtil.isNotBlank(command.getElecInvoiceNumber())) {
            body.put("elecInvoiceNumber", command.getElecInvoiceNumber());
            log.info("快捷冲红使用 elecInvoiceNumber = {}", command.getElecInvoiceNumber());
        } else if (StrUtil.isNotBlank(command.getOriginalInvoiceNo())) {
            body.put("elecInvoiceNumber", command.getOriginalInvoiceNo());
            log.info("快捷冲红使用 originalInvoiceNo = {}", command.getOriginalInvoiceNo());
        } else {
            log.error("快捷冲红：发票号码为空！ElecInvoiceNumber 和 OriginalInvoiceNo 都为空！");
        }

        JSONObject result = httpClient.call(METHOD_FAST_RED, body, false);

        String serialNo = result.getString("invoiceSerialNum");
        log.info("诺诺快捷冲红提交成功 billNo={}, serialNo={}", command.getBillNo(), serialNo);

        InvoiceResult invoiceResult = InvoiceResult.success(serialNo, serialNo);
        invoiceResult.setSerialNo(serialNo);
        invoiceResult.setPlatformRequestId(serialNo);
        return invoiceResult;
    }

    /**
     * 直接开具红票（当无需红字确认单时使用）
     * 用于当月开具的发票直接冲红场景
     */
    private InvoiceResult issueRedInvoice(RedFlushCommand command) {
        log.info("诺诺直接开具红票（无需红字确认单） billNo={}", command.getBillNo());

        // 使用原发票的platformRequestId作为billNo，空字符串作为billUuid
        // 这样诺诺API可以识别是直接冲红场景
        RedConfirmResult confirmResult = new RedConfirmResult();
        confirmResult.setBillNo(StrUtil.isNotBlank(command.getPlatformRequestId())
                ? command.getPlatformRequestId()
                : command.getOriginalInvoiceNo());
        confirmResult.setBillUuid(""); // 空UUID表示无需红字确认单

        return doFastRedFlush(command, confirmResult);
    }

    // =====================================================================
    // 四、补推发票
    // =====================================================================

    @Override
    public void deliver(DeliverCommand command) {
        // 诺诺暂不支持独立的补推接口，通过开票时的 pushMode 控制
        // 如需补推可重新开票（cancelInvoice + requestBillingNew），此处记录日志
        log.warn("诺诺平台暂不支持独立补推，invoiceNo={}, deliverType={}",
                command.getInvoiceNo(), command.getDeliverType());
    }

    // =====================================================================
    // 内部辅助类
    // =====================================================================

    /**
     * 红字确认单结果（内部流转用）
     */
    private static class RedConfirmResult {
        private String billId;     // 红字确认单申请号（Step1 返回）
        private String billNo;     // 红字确认单编号（Step2 返回）
        private String billUuid;   // 红字确认单 uuid（Step2 返回）

        public String getBillId()    { return billId; }
        public void   setBillId(String billId)    { this.billId = billId; }
        public String getBillNo()    { return billNo; }
        public void   setBillNo(String billNo)    { this.billNo = billNo; }
        public String getBillUuid()  { return billUuid; }
        public void   setBillUuid(String billUuid) { this.billUuid = billUuid; }
    }
}
