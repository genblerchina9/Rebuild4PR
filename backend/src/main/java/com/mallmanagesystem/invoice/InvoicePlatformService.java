package com.mallmanagesystem.invoice;

import com.mallmanagesystem.invoice.command.DeliverCommand;
import com.mallmanagesystem.invoice.command.InvoiceIssueCommand;
import com.mallmanagesystem.invoice.command.RedFlushCommand;
import com.mallmanagesystem.invoice.result.InvoiceResult;

/**
 * 开票平台服务接口
 * <p>
 * 所有开票平台必须实现此接口。策略模式核心抽象。
 * </p>
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-12
 */
public interface InvoicePlatformService {

    /**
     * 获取平台代码
     *
     * @return 平台代码，如 BAIWANG、AISINO 等
     */
    String getPlatformCode();

    /**
     * 开具发票
     *
     * @param command 开票指令
     * @return 开票结果
     */
    InvoiceResult issue(InvoiceIssueCommand command);

    /**
     * 红冲发票
     *
     * @param command 红冲指令
     * @return 红冲结果
     */
    InvoiceResult redFlush(RedFlushCommand command);

    /**
     * 查询发票状态
     *
     * @param billNo   业务单号
     * @param invoiceNo 发票号码（二选一）
     * @param queryType 查询类型: 1=按发票号, 2=按订单号
     * @return 查询结果
     */
    InvoiceResult query(String billNo, String invoiceNo, String queryType);

    /**
     * 补推发票
     *
     * @param command 补交付指令
     */
    void deliver(DeliverCommand command);
}