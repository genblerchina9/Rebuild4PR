package com.mallmanagesystem.voucher.adapter.nc;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * NC ERP连接配置
 * 对应 application.yml 中 erp.nc.* 配置项
 */
@Data
@Component
@ConfigurationProperties(prefix = "erp.nc")
public class NcConfig {

    /** NC服务器地址，如 http://localhost:8100 */
    private String serverUrl = "http://localhost:8100";

    /** NC接口路径，如 /yonyou/insertOrUpdateBill */
    private String apiPath = "/yonyou/insertOrUpdateBill";

    /** NC任务配置文件路径 */
    private String rootTask = "D:\\nc_home\\ierp\\bin\\account.xml";

    /** NC登录用户ID */
    private String userid = "";

    /** NC登录密码 */
    private String password = "";

    /** NC集团编码 */
    private String billionCorpCode = "";

    /** 发送方标识 */
    private String sender = "voucher";

    /** 接收方标识 */
    private String receive = "nc";

    /** 单据类型 */
    private String billType = "voucher";

    /** 处理类型 */
    private String proc = "add";

    /** 操作类型 */
    private String operation = "insert";

    /** 字符编码（NC要求GB2312） */
    private String charset = "GB2312";

    /** 连接超时（毫秒） */
    private int connectTimeout = 30000;

    /** 读取超时（毫秒） */
    private int readTimeout = 60000;
}
