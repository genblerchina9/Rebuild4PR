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
            log.info("百望青云红冲请求 - 原发票号码: {}, 原订单号: {}, 平台流水号: {}, 数电票号码: {}",
                    command.getOriginalInvoiceNo(), command.getOriginalOrderNo(),
                    command.getPlatformRequestId(), command.getElecInvoiceNumber());

            // 构建红冲请求
            Map<String, Object> request = new HashMap<>();
            request.put("orderNo", command.getBillNo());
            request.put("taxNo", httpClient.getDefaultTaxNo());

            // 百望青云红冲需要原蓝票的数电发票号码
            if (StrUtil.isNotBlank(command.getElecInvoiceNumber())) {
                request.put("originalDigitInvoiceNo", command.getElecInvoiceNumber());
            }

            // 原始订单号（可选，作为备用查找条件）
            if (StrUtil.isNotBlank(command.getOriginalOrderNo())) {
                request.put("originalOrderNo", command.getOriginalOrderNo());
            }

            // 平台流水号（可选）
            if (StrUtil.isNotBlank(command.getPlatformRequestId())) {
                request.put("serialNo", command.getPlatformRequestId());
            }

            // 原发票号码（可选）
            if (StrUtil.isNotBlank(command.getOriginalInvoiceNo())) {
                request.put("originalInvoiceNo", command.getOriginalInvoiceNo());
            }

            request.put("redReason", command.getReason());

            // 备注字段（根据百望青云官方文档，备注字段为 remarks）
            if (StrUtil.isNotBlank(command.getRemark())) {
                request.put("remarks", command.getRemark());
                log.info("红冲备注(remarks): {}", command.getRemark());
            }

            // 快捷冲红类型：1=快捷冲红（自动开具红票）
            // 根据官方文档，fastIssueRedType=1 会自动开具红字发票
            request.put("fastIssueRedType", "1");

            log.info("百望青云红冲请求参数: {}", request);

            // 调用红冲接口
            Map<String, Object> response = httpClient.post("/qing-yun/invoice/fast-issue-red", request, Map.class);

            log.info("========== 百望青云红冲响应原始数据 START ==========");
            log.info("红冲响应完整JSON: {}", JSON.toJSONString(response, true));
            log.info("========== 百望青云红冲响应原始数据 END ==========");

            // 根据百望青云官方文档，红冲接口响应只返回以下字段：
            // - serialNo (redSerialNo): 申请流水号
            // - orderNo (redOrderNo): 开票单号
            // - redInfoSerialNo (redInfoApplyNo): 红字信息表申请号
            // - redConfirmSerialNo: 红字确认单申请号
            // 红票的发票号码、PDF URL等完整信息需要通过查询接口获取

            // 提取红冲响应中的关键字段
            String redSerialNo = response.get("serialNo") != null ? response.get("serialNo").toString() : null;
            String redOrderNo = response.get("orderNo") != null ? response.get("orderNo").toString() : null;
            String redInfoApplyNo = response.get("redInfoSerialNo") != null ? response.get("redInfoSerialNo").toString() : null;
            String redConfirmSerialNo = response.get("redConfirmSerialNo") != null ? response.get("redConfirmSerialNo").toString() : null;

            // 重要：百望青云红冲响应返回的是 redConfirmSerialNo（申请流水号），不是 serialNo
            // 如果 serialNo 为空，则使用 redConfirmSerialNo 作为流水号
            if (StrUtil.isBlank(redSerialNo) && StrUtil.isNotBlank(redConfirmSerialNo)) {
                redSerialNo = redConfirmSerialNo;
                log.info("使用 redConfirmSerialNo 作为流水号: {}", redSerialNo);
            }

            log.info("红冲响应关键字段:");
            log.info("  - serialNo (申请流水号): {}", redSerialNo);
            log.info("  - orderNo (开票单号): {}", redOrderNo);
            log.info("  - redInfoSerialNo (红字信息表申请号): {}", redInfoApplyNo);
            log.info("  - redConfirmSerialNo (红字确认单申请号): {}", redConfirmSerialNo);

            // 使用开票单号查询红票完整信息
            // 优先使用 redOrderNo，如果没有则使用 command.getBillNo()
            String queryOrderNo = StrUtil.isNotBlank(redOrderNo) ? redOrderNo : command.getBillNo();

            if (StrUtil.isBlank(queryOrderNo)) {
                log.warn("红冲成功但无法查询红票信息：缺少开票单号");
                InvoiceResult result = new InvoiceResult();
                result.setSuccess(true);
                result.setRawData(response);
                result.setPlatformRequestId(redSerialNo);
                if (StrUtil.isNotBlank(redConfirmSerialNo)) {
                    result.getRawData().put("redConfirmSerialNo", redConfirmSerialNo);
                }
                return result;
            }

            // 轮询查询红票信息，直到开票完成或超时
            // 百望青云红票开具可能需要5-30秒
            InvoiceResult queryResult = pollForRedInvoice(queryOrderNo, 30, 3000);

            if (queryResult.isSuccess() && StrUtil.isNotBlank(queryResult.getInvoiceNo())) {
                log.info("成功获取红票完整信息 - 发票号码: {}, 数电票号码: {}, PDF: {}, 流水号: {}",
                        queryResult.getInvoiceNo(), queryResult.getElecInvoiceNumber(),
                        queryResult.getPdfUrl(), queryResult.getPlatformRequestId());

                // 将红冲响应中的关键字段合并到结果中
                if (queryResult.getRawData() == null) {
                    queryResult.setRawData(new HashMap<String, Object>());
                }
                queryResult.getRawData().put("redSerialNo", redSerialNo);
                queryResult.getRawData().put("redOrderNo", redOrderNo);
                queryResult.getRawData().put("redInfoApplyNo", redInfoApplyNo);
                queryResult.getRawData().put("redConfirmSerialNo", redConfirmSerialNo);

                // 标记为红票
                queryResult.setInvoiceType("2"); // 2=红票

                // 重要：确保 platformRequestId 被设置，用于后续查询
                // 如果查询结果没有流水号，使用红冲响应中的 redSerialNo（即 redConfirmSerialNo）
                if (StrUtil.isBlank(queryResult.getPlatformRequestId()) && StrUtil.isNotBlank(redSerialNo)) {
                    queryResult.setPlatformRequestId(redSerialNo);
                    log.info("红票查询结果无流水号，使用红冲响应的流水号: {}", redSerialNo);
                }

                return queryResult;
            } else if (queryResult.isSuccess() && StrUtil.isNotBlank(queryResult.getPlatformRequestId())) {
                // invoiceNo为空但查到了serialNo，说明红票正在开具中
                log.info("红票正在开具中 - 已获取流水号: {}, 订单号: {}",
                        queryResult.getPlatformRequestId(), queryOrderNo);

                // 返回查询结果（包含serialNo），供后续刷新使用
                if (queryResult.getRawData() == null) {
                    queryResult.setRawData(new HashMap<String, Object>());
                }
                queryResult.getRawData().put("redOrderNo", queryOrderNo);
                queryResult.getRawData().put("redConfirmSerialNo", redConfirmSerialNo);
                queryResult.setInvoiceType("2"); // 标记为红票

                return queryResult;
            } else {
                log.warn("查询红票信息失败，返回红冲响应基本信息 - queryOrderNo: {}", queryOrderNo);
                // 查询失败，但红冲已成功提交，返回基本信息
                InvoiceResult result = new InvoiceResult();
                result.setSuccess(true);
                result.setInvoiceType("2"); // 标记为红票
                // 重要：设置流水号，供后续查询使用
                // redSerialNo 已经包含了 redConfirmSerialNo（如果 serialNo 为空的话）
                result.setPlatformRequestId(redSerialNo);
                // 保存查询订单号和确认单号，供后续手动查询使用
                result.setRawData(new HashMap<String, Object>());
                result.getRawData().put("redOrderNo", queryOrderNo);
                result.getRawData().put("redConfirmSerialNo", redConfirmSerialNo);
                if (response != null) {
                    result.getRawData().putAll(response);
                }
                log.info("红冲成功但查询红票信息失败，返回基本信息 - platformRequestId: {}, redOrderNo: {}",
                        redSerialNo, queryOrderNo);
                return result;
            }

        } catch (QingyunApiException e) {
            log.error("百望青云红冲失败 - 原发票号码: {}, 错误码: {}, 错误信息: {}",
                    command.getOriginalInvoiceNo(), e.getCode(), e.getMessage());
            return InvoiceResult.failed(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("百望青云红冲异常 - 原发票号码: {}, 错误: {}", command.getOriginalInvoiceNo(), e.getMessage(), e);
            return InvoiceResult.failed("RED_FLUSH_FAILED", "红冲发票失败: " + e.getMessage());
        }
    }

    /**
     * 根据开票单号查询发票信息（内部方法，用于红冲后查询红票）
     */
    private InvoiceResult queryByOrderNo(String orderNo) {
        try {
            log.info("查询发票信息 - 开票单号: {}", orderNo);

            // 构建查询请求
            Map<String, Object> request = new HashMap<>();
            request.put("taxNo", httpClient.getDefaultTaxNo());
            request.put("orderNos", Collections.singletonList(orderNo));

            // 调用接口 - 百望青云查询接口返回的是数组
            String responseStr = httpClient.postRaw("/qing-yun/invoice/query", request);
            log.info("查询响应: {}", responseStr);

            // 解析数组响应
            com.alibaba.fastjson.JSONArray responseArray = JSON.parseArray(responseStr);
            if (responseArray == null || responseArray.isEmpty()) {
                log.warn("查询结果为空 - 开票单号: {}", orderNo);
                return InvoiceResult.failed("NO_DATA", "查询结果为空");
            }

            // 遍历结果，查找红票（invoiceType=2）
            for (int i = 0; i < responseArray.size(); i++) {
                Map<String, Object> responseMap = responseArray.getObject(i, Map.class);
                String invoiceType = responseMap.get("invoiceType") != null ? responseMap.get("invoiceType").toString() : null;

                log.info("查询结果[{}] - invoiceType: {}, invoiceNo: {}",
                        i, invoiceType, responseMap.get("invoiceNo"));

                // 优先返回红票（invoiceType=2）
                if ("2".equals(invoiceType)) {
                    log.info("找到红票记录");
                    return parseQueryResponse(responseMap);
                }
            }

            // 如果没有红票，返回第一条记录
            Map<String, Object> firstResult = responseArray.getObject(0, Map.class);
            return parseQueryResponse(firstResult);

        } catch (Exception e) {
            log.error("查询发票异常 - 开票单号: {}, 错误: {}", orderNo, e.getMessage(), e);
            return InvoiceResult.failed("QUERY_FAILED", "查询发票失败: " + e.getMessage());
        }
    }

    /**
     * 轮询查询红票信息，直到开票完成或超时
     *
     * @param orderNo       开票单号
     * @param timeoutSeconds 超时时间（秒）
     * @param intervalMs     轮询间隔（毫秒）
     * @return 红票查询结果
     */
    private InvoiceResult pollForRedInvoice(String orderNo, int timeoutSeconds, int intervalMs) {
        log.info("开始轮询红票信息 - 开票单号: {}, 超时: {}秒, 间隔: {}毫秒", orderNo, timeoutSeconds, intervalMs);

        long startTime = System.currentTimeMillis();
        long timeoutMs = timeoutSeconds * 1000L;
        int attempt = 0;

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            attempt++;

            try {
                // 等待指定间隔
                if (attempt > 1) {
                    Thread.sleep(intervalMs);
                }

                log.info("轮询红票第{}次尝试 - 开票单号: {}", attempt, orderNo);

                // 构建查询请求
                Map<String, Object> request = new HashMap<>();
                request.put("taxNo", httpClient.getDefaultTaxNo());
                request.put("orderNos", Collections.singletonList(orderNo));

                // 调用接口
                String responseStr = httpClient.postRaw("/qing-yun/invoice/query", request);
                log.debug("轮询响应: {}", responseStr);

                // 解析数组响应
                com.alibaba.fastjson.JSONArray responseArray = JSON.parseArray(responseStr);
                if (responseArray == null || responseArray.isEmpty()) {
                    log.info("轮询第{}次 - 查询结果为空，继续等待", attempt);
                    continue;
                }

                // 遍历结果，查找红票（invoiceType=2）
                for (int i = 0; i < responseArray.size(); i++) {
                    Map<String, Object> responseMap = responseArray.getObject(i, Map.class);
                    String invoiceType = responseMap.get("invoiceType") != null ? responseMap.get("invoiceType").toString() : null;
                    String status = responseMap.get("status") != null ? responseMap.get("status").toString() : null;
                    String invoiceNo = responseMap.get("invoiceNo") != null ? responseMap.get("invoiceNo").toString() : "";
                    String statusMessage = responseMap.get("statusMessage") != null ? responseMap.get("statusMessage").toString() : "";

                    log.info("轮询第{}次 - 结果[{}]: invoiceType={}, status={}, invoiceNo={}, message={}",
                            attempt, i, invoiceType, status, invoiceNo, statusMessage);

                    // 查找红票（invoiceType=2）
                    if ("2".equals(invoiceType)) {
                        // 状态 01 = 开票完成
                        if ("01".equals(status)) {
                            log.info("红票开具完成 - 发票号码: {}, 状态: {}", invoiceNo, statusMessage);

                            // 解析并返回完整信息
                            InvoiceResult result = parseQueryResponse(responseMap);
                            result.setInvoiceType("2"); // 标记为红票
                            return result;
                        } else {
                            log.info("红票状态为 {} ({}), 继续等待...", status, statusMessage);
                        }
                    }
                }

            } catch (Exception e) {
                log.warn("轮询红票异常 - 尝试: {}, 错误: {}", attempt, e.getMessage());
                // 继续轮询，不因单次异常而中断
            }
        }

        // 超时
        log.warn("轮询红票超时 - 开票单号: {}, 尝试次数: {}, 耗时: {}毫秒",
                orderNo, attempt, System.currentTimeMillis() - startTime);

        // 返回失败结果
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(false);
        result.setErrorCode("RED_INVOICE_TIMEOUT");
        result.setErrorMessage("红票开具超时，请稍后手动查询");
        return result;
    }

    @Override
    public InvoiceResult query(String billNo, String invoiceNo, String queryType) {
        try {
            log.info("百望青云查询请求 - 业务单号: {}, 发票号码: {}, 查询类型: {}", billNo, invoiceNo, queryType);

            // 特殊处理：RED-PAGE: 前缀表示使用 query-page 接口按订单号查询
            if (billNo != null && billNo.startsWith("RED-PAGE:")) {
                String orderNo = billNo.substring(9); // 去掉 "RED-PAGE:" 前缀
                log.info("检测到 RED-PAGE: 前缀，使用 query-page 接口按订单号查询: orderNo={}", orderNo);
                return queryByPage(orderNo, invoiceNo);
            }

            // 特殊处理：当 billNo 为空但 invoiceNo 不为空时，使用 query-page 接口按数电发票号码查询
            if (StrUtil.isBlank(billNo) && StrUtil.isNotBlank(invoiceNo)) {
                log.info("billNo为空但invoiceNo不为空，使用 query-page 接口按数电发票号码查询: {}", invoiceNo);
                return queryByDigitInvoiceNo(invoiceNo);
            }

            // 构建查询请求
            Map<String, Object> request = new HashMap<>();
            request.put("taxNo", httpClient.getDefaultTaxNo());

            // 百望青云查询接口参数要求：
            // - serialNos: List<String> 请求流水号列表（用于按流水号查询）
            // - orderNos: List<String> 订单号列表（用于按订单号查询）
            // - invoiceNo: 发票号码（单个）
            if (StrUtil.isNotBlank(billNo)) {
                // 判断 billNo 是订单号还是流水号
                // 订单号格式：INV202603250005-xxx 或 RED-INV202603250005-xxx（红票拼接订单号）
                // 流水号格式：纯数字 26032519540579000076 或 redConfirmSerialNo: 1486453252352937984
                if (billNo.startsWith("INV")) {
                    // 原始蓝票订单号，使用 orderNos
                    request.put("orderNos", Collections.singletonList(billNo));
                    log.info("使用 orderNos 参数查询: {}", billNo);
                } else if (billNo.startsWith("RED-INV")) {
                    // 红票拼接订单号（RED-INVxxx），需要查询原始蓝票来获取红票信息
                    // 百望青云的红票和蓝票共用同一个订单号查询
                    String originalOrderNo = billNo.substring(4); // 去掉 "RED-" 前缀
                    request.put("orderNos", Collections.singletonList(originalOrderNo));
                    log.info("红票订单号转换: {} -> {}, 使用 orderNos 参数查询", billNo, originalOrderNo);
                } else if (billNo.startsWith("RED-INVREC")) {
                    // 红票记录号格式 RED-INVRECxxx，不是有效的查询参数
                    // 尝试使用流水号查询
                    request.put("serialNos", Collections.singletonList(billNo));
                    log.info("红票记录号格式, 尝试使用 serialNos 参数查询: {}", billNo);
                } else {
                    // 看起来像流水号（包括 redConfirmSerialNo），使用 serialNos
                    request.put("serialNos", Collections.singletonList(billNo));
                    log.info("使用 serialNos 参数查询: {}", billNo);
                }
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

            // 判断是否查询红票
            boolean isRedInvoiceQuery = billNo != null && billNo.startsWith("RED-");

            // 如果是查询红票，需要遍历结果找到 invoiceType=2 的记录
            if (isRedInvoiceQuery) {
                log.info("查询红票，遍历结果查找 invoiceType=2 的记录");
                for (int i = 0; i < responseArray.size(); i++) {
                    Map<String, Object> responseMap = responseArray.getObject(i, Map.class);
                    String invoiceType = responseMap.get("invoiceType") != null ? responseMap.get("invoiceType").toString() : null;
                    log.info("结果[{}] invoiceType: {}", i, invoiceType);
                    if ("2".equals(invoiceType)) {
                        log.info("找到红票记录 - 索引: {}", i);
                        InvoiceResult result = parseQueryResponse(responseMap);
                        result.setInvoiceType("2"); // 标记为红票
                        return result;
                    }
                }
                log.warn("未找到红票记录 (invoiceType=2)");
                return InvoiceResult.failed("NO_RED_INVOICE", "未找到红票记录");
            }

            // 普通查询，取第一个结果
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

    /**
     * 使用 query-page 接口查询发票信息
     * <p>
     * 百望青云有两个查询接口：
     * - /qing-yun/invoice/query: 批量查询，支持 serialNos、orderNos 参数
     * - /qing-yun/invoice/query-page: 分页查询，支持 orderNo、serialNo、digitInvoiceNo 等参数
     * <p>
     * 红票查询需要使用 query-page 接口，按订单号或数电票号码查询
     *
     * @param orderNo        订单号（红票订单号，如 RED-INVxxx 或百望返回的 redOrderNo）
     * @param digitInvoiceNo 数电发票号码（20位），可选
     * @return 发票查询结果
     */
    private InvoiceResult queryByPage(String orderNo, String digitInvoiceNo) {
        try {
            log.info("使用 query-page 接口查询: orderNo={}, digitInvoiceNo={}", orderNo, digitInvoiceNo);

            // 构建查询请求
            Map<String, Object> request = new HashMap<>();
            request.put("taxNo", httpClient.getDefaultTaxNo());
            request.put("serialNo", null);  // 明确传 null
            request.put("pageNo", "1");
            request.put("pageSize", "100");

            // 优先使用订单号查询
            if (StrUtil.isNotBlank(orderNo)) {
                request.put("orderNo", orderNo);
            } else if (StrUtil.isNotBlank(digitInvoiceNo)) {
                request.put("digitInvoiceNo", digitInvoiceNo);
            } else {
                log.warn("query-page 缺少查询参数：orderNo 和 digitInvoiceNo 都为空");
                return InvoiceResult.failed("NO_PARAM", "缺少查询参数");
            }

            log.info("query-page 请求参数: {}", request);

            // 调用分页查询接口
            String responseStr = httpClient.postRaw("/qing-yun/invoice/query-page", request);
            log.info("query-page 响应: {}", responseStr);

            // 解析响应 - query-page 返回的是分页对象
            com.alibaba.fastjson.JSONObject responseObj = JSON.parseObject(responseStr);
            if (responseObj == null) {
                log.warn("query-page 响应为空");
                return InvoiceResult.failed("NO_DATA", "查询结果为空");
            }

            // 获取发票列表
            com.alibaba.fastjson.JSONArray invoiceList = responseObj.getJSONArray("list");
            if (invoiceList == null || invoiceList.isEmpty()) {
                // 也可能是直接返回数组
                invoiceList = responseObj.getJSONArray("data");
            }
            if (invoiceList == null || invoiceList.isEmpty()) {
                log.warn("query-page 返回的发票列表为空");
                return InvoiceResult.failed("NO_DATA", "未找到对应发票");
            }

            log.info("query-page 返回 {} 条发票记录", invoiceList.size());

            // 遍历结果，优先返回红票（invoiceType=2）
            InvoiceResult blueInvoiceResult = null;
            for (int i = 0; i < invoiceList.size(); i++) {
                Map<String, Object> responseMap = invoiceList.getObject(i, Map.class);
                String invoiceType = responseMap.get("invoiceType") != null ? responseMap.get("invoiceType").toString() : null;
                String invoiceNo = responseMap.get("invoiceNo") != null ? responseMap.get("invoiceNo").toString() : "";
                String digitNo = responseMap.get("digitInvoiceNo") != null ? responseMap.get("digitInvoiceNo").toString() : "";
                String serialNo = responseMap.get("serialNo") != null ? responseMap.get("serialNo").toString() : "";

                log.info("query-page 结果[{}] - invoiceType: {}, invoiceNo: {}, digitInvoiceNo: {}, serialNo: {}",
                        i, invoiceType, invoiceNo, digitNo, serialNo);

                // 优先返回红票（invoiceType=2）
                if ("2".equals(invoiceType)) {
                    log.info("找到红票记录 - 索引: {}", i);
                    InvoiceResult result = parseQueryResponse(responseMap);
                    result.setInvoiceType("2"); // 标记为红票
                    return result;
                }

                // 保存蓝票结果作为备选
                if (blueInvoiceResult == null && "1".equals(invoiceType)) {
                    blueInvoiceResult = parseQueryResponse(responseMap);
                }
            }

            // 如果没有红票，返回蓝票
            if (blueInvoiceResult != null) {
                log.info("未找到红票，返回蓝票记录");
                return blueInvoiceResult;
            }

            // 如果都没有，返回第一条记录
            Map<String, Object> firstResult = invoiceList.getObject(0, Map.class);
            return parseQueryResponse(firstResult);

        } catch (Exception e) {
            log.error("query-page 查询异常 - orderNo: {}, digitInvoiceNo: {}, 错误: {}", orderNo, digitInvoiceNo, e.getMessage(), e);
            return InvoiceResult.failed("QUERY_FAILED", "查询发票失败: " + e.getMessage());
        }
    }

    /**
     * 根据数电发票号码查询（兼容旧调用）
     */
    private InvoiceResult queryByDigitInvoiceNo(String digitInvoiceNo) {
        return queryByPage(null, digitInvoiceNo);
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

        // 含税标识：1=含税（goodsPrice传含税单价，避免平台反算精度丢失）
        request.put("priceTaxMark", "1");

        // 开票员、复核人、收款人（仅当有值时才发送，不使用硬编码默认值）
        // 这些字段会显示在发票上，应该由用户在申请时指定或从系统配置读取
        if (StrUtil.isNotBlank(command.getDrawer())) {
            request.put("drawer", command.getDrawer());
        }
        if (StrUtil.isNotBlank(command.getChecker())) {
            request.put("checker", command.getChecker());
        }
        if (StrUtil.isNotBlank(command.getPayee())) {
            request.put("payee", command.getPayee());
        }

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

                // 含税金额（直接传入精确值）
                if (item.getAmount() != null) {
                    detail.put("goodsTotalPriceTax", item.getAmount().setScale(2, RoundingMode.HALF_UP).toString());
                }

                // 含税单价（priceTaxMark=1，平台直接用此值，不再反算）
                if (item.getUnitPrice() != null) {
                    detail.put("goodsPrice", item.getUnitPrice().setScale(2, RoundingMode.HALF_UP).toString());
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

        // 备注字段（使用用户输入的备注，不添加硬编码内容）
        // 根据百望青云官方文档，备注字段为 remarks
        if (StrUtil.isNotBlank(command.getRemark())) {
            request.put("remarks", command.getRemark());
            log.info("发票备注(remarks): {}", command.getRemark());
        }

        // 价税合计（百望青云必填，否则报"取默认商品时订单总金额不能为空"）
        BigDecimal totalPriceTax = command.getTotalAmount();
        if (totalPriceTax == null || totalPriceTax.compareTo(BigDecimal.ZERO) <= 0) {
            // 兜底：从商品明细含税金额汇总
            totalPriceTax = BigDecimal.ZERO;
            for (InvoiceIssueCommand.InvoiceItem item : command.getItems()) {
                if (item.getAmount() != null) {
                    totalPriceTax = totalPriceTax.add(item.getAmount());
                }
            }
        }
        if (totalPriceTax.compareTo(BigDecimal.ZERO) > 0) {
            request.put("invoiceTotalPriceTax", totalPriceTax.setScale(2, RoundingMode.HALF_UP).toString());
        }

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

        // 发票日期 - 百望青云可能用 invoiceDate 或 invoiceTime
        if (response.get("invoiceDate") != null) {
            result.setInvoiceDate(response.get("invoiceDate").toString());
        }
        if (response.get("invoiceTime") != null) {
            result.setInvoiceDate(response.get("invoiceTime").toString());
        }

        // 发票金额 - 百望青云可能用 totalAmount 或 invoiceTotalPriceTax
        if (response.get("totalAmount") != null) {
            try {
                result.setInvoiceAmount(new BigDecimal(response.get("totalAmount").toString()));
            } catch (NumberFormatException ignored) {
            }
        }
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

        // 电子发票号码（百望青云用 digitInvoiceNo）
        if (response.get("digitInvoiceNo") != null) {
            result.setElecInvoiceNumber(response.get("digitInvoiceNo").toString());
        }
        // 兼容其他命名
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

        log.info("百望青云开票成功 - 发票号码: {}, 电子发票号码: {}, 金额: {}",
                result.getInvoiceNo(), result.getElecInvoiceNumber(), result.getInvoiceAmount());

        return result;
    }

    /**
     * 解析红冲响应
     * 百望青云红冲响应包含红字发票信息，字段名与蓝票不同：
     * - redInvoiceNo: 红字发票号码
     * - redDigitInvoiceNo: 红字数电票号码
     * - redInvoiceUrl: 红字发票PDF地址
     * - redInvoiceAmount: 红字发票金额
     * 同时也兼容普通发票字段（invoiceNo, digitInvoiceNo等）
     */
    private InvoiceResult parseRedFlushResponse(Map<String, Object> response) {
        InvoiceResult result = new InvoiceResult();
        result.setSuccess(true);
        result.setRawData(response);

        // 1. 优先读取红字发票专用字段
        // 红字发票号码
        if (response.get("redInvoiceNo") != null) {
            result.setInvoiceNo(response.get("redInvoiceNo").toString());
            log.info("解析到红字发票号码(redInvoiceNo): {}", result.getInvoiceNo());
        }
        // 红字数电票号码
        if (response.get("redDigitInvoiceNo") != null) {
            result.setElecInvoiceNumber(response.get("redDigitInvoiceNo").toString());
            log.info("解析到红字数电票号码(redDigitInvoiceNo): {}", result.getElecInvoiceNumber());
        }
        // 红字发票PDF地址
        if (response.get("redInvoiceUrl") != null) {
            result.setPdfUrl(response.get("redInvoiceUrl").toString());
            log.info("解析到红字发票PDF(redInvoiceUrl): {}", result.getPdfUrl());
        }
        // 红字发票金额
        if (response.get("redInvoiceAmount") != null) {
            try {
                result.setInvoiceAmount(new BigDecimal(response.get("redInvoiceAmount").toString()));
                log.info("解析到红字发票金额(redInvoiceAmount): {}", result.getInvoiceAmount());
            } catch (NumberFormatException ignored) {
            }
        }

        // 2. 如果红字专用字段为空，尝试读取普通发票字段（兼容不同版本API）
        if (result.getInvoiceNo() == null && response.get("invoiceNo") != null) {
            result.setInvoiceNo(response.get("invoiceNo").toString());
            log.info("使用普通字段(invoiceNo): {}", result.getInvoiceNo());
        }
        if (result.getElecInvoiceNumber() == null && response.get("digitInvoiceNo") != null) {
            result.setElecInvoiceNumber(response.get("digitInvoiceNo").toString());
            log.info("使用普通字段(digitInvoiceNo): {}", result.getElecInvoiceNumber());
        }
        if (result.getPdfUrl() == null && response.get("pdfUrl") != null) {
            result.setPdfUrl(response.get("pdfUrl").toString());
            log.info("使用普通字段(pdfUrl): {}", result.getPdfUrl());
        }
        if (result.getInvoiceAmount() == null) {
            if (response.get("totalAmount") != null) {
                try {
                    result.setInvoiceAmount(new BigDecimal(response.get("totalAmount").toString()));
                } catch (NumberFormatException ignored) {
                }
            }
            if (response.get("invoiceTotalPriceTax") != null) {
                try {
                    result.setInvoiceAmount(new BigDecimal(response.get("invoiceTotalPriceTax").toString()));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        // 3. 其他公共字段
        // 发票日期
        if (response.get("invoiceDate") != null) {
            result.setInvoiceDate(response.get("invoiceDate").toString());
        }
        if (response.get("invoiceTime") != null) {
            result.setInvoiceDate(response.get("invoiceTime").toString());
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
        // 平台请求ID
        if (response.get("serialNo") != null) {
            result.setPlatformRequestId(response.get("serialNo").toString());
        }

        log.info("红冲响应解析完成 - 红字发票号: {}, 红字数电票号: {}, 金额: {}, PDF: {}",
                result.getInvoiceNo(), result.getElecInvoiceNumber(),
                result.getInvoiceAmount(), result.getPdfUrl());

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

        // 流水号 - 百望青云用 serialNo（用于后续查询）
        if (response.get("serialNo") != null) {
            result.setPlatformRequestId(response.get("serialNo").toString());
            log.info("百望青云流水号(serialNo): {}", response.get("serialNo"));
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
