package com.mallmanagesystem.invoice.nuonuo;

import com.alibaba.fastjson.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit4.SpringRunner;

import java.math.BigDecimal;

/**
 * 诺诺开票接口集成测试
 * 使用项目实际的配置和HttpClient
 */
@RunWith(SpringRunner.class)
@SpringBootTest
public class NuonuoInvoiceIntegrationTest {

    @Autowired
    private NuonuoHttpClient httpClient;

    /**
     * 测试开票接口 - 项目当前实现格式
     */
    @Test
    public void testIssueInvoice_ProjectFormat() {
        try {
            JSONObject order = buildProjectFormatOrder();
            System.out.println("\n========================================");
            System.out.println("测试模式1：项目当前实现格式");
            System.out.println("========================================");
            System.out.println("请求报文：\n" + order.toJSONString());

            JSONObject result = httpClient.call("nuonuo.OpeMplatform.requestBillingNew", order);

            System.out.println("\n响应成功！");
            System.out.println("结果：" + result.toJSONString());
        } catch (Exception e) {
            System.out.println("\n请求失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 测试开票接口 - 官方示例格式（添加更多字段）
     */
    @Test
    public void testIssueInvoice_OfficialFormat() {
        try {
            JSONObject order = buildOfficialFormatOrder();
            System.out.println("\n========================================");
            System.out.println("测试模式2：官方示例格式");
            System.out.println("========================================");
            System.out.println("请求报文：\n" + order.toJSONString());

            JSONObject result = httpClient.call("nuonuo.OpeMplatform.requestBillingNew", order);

            System.out.println("\n响应成功！");
            System.out.println("结果：" + result.toJSONString());
        } catch (Exception e) {
            System.out.println("\n请求失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 测试开票接口 - 航信NEW格式（完整字段）
     */
    @Test
    public void testIssueInvoice_HangxinFormat() {
        try {
            JSONObject order = buildHangxinFormatOrder();
            System.out.println("\n========================================");
            System.out.println("测试模式3：航信NEW格式");
            System.out.println("========================================");
            System.out.println("请求报文：\n" + order.toJSONString());

            JSONObject result = httpClient.call("nuonuo.OpeMplatform.requestBillingNew", order);

            System.out.println("\n响应成功！");
            System.out.println("结果：" + result.toJSONString());
        } catch (Exception e) {
            System.out.println("\n请求失败：" + e.getMessage());
            e.printStackTrace();
        }
    }

    // ==================== 构建不同格式的订单 ====================

    /**
     * 项目当前实现格式（精简版）
     */
    private JSONObject buildProjectFormatOrder() {
        JSONObject order = new JSONObject();
        order.put("orderNo", "TEST_PROJ_" + System.currentTimeMillis());
        order.put("invoiceDate", "2026-03-16 12:00:00");
        order.put("invoiceType", "1");
        order.put("invoiceLine", "pc");
        order.put("listFlag", "0");
        order.put("naturalPersonFlag", "0");
        order.put("showCheckerType", "0");
        order.put("showBankAccountType", "0");
        order.put("buyerName", "测试购方");
        order.put("buyerPhone", "13800138000");
        order.put("email", "test@example.com");
        order.put("pushMode", "2");
        order.put("remark", "测试开票-项目格式");

        // 商品明细
        JSONObject detail = new JSONObject();
        detail.put("goodsCode", "3040602040000000000");
        detail.put("goodsName", "测试商品");
        detail.put("unit", "次");
        detail.put("num", "1");
        detail.put("price", "100.00");
        detail.put("taxRate", "0.06");
        detail.put("withTaxFlag", "1");
        detail.put("taxExcludedAmount", "94.34");
        detail.put("tax", "5.66");
        detail.put("taxIncludedAmount", "100.00");
        detail.put("invoiceLineProperty", "0");
        detail.put("favouredPolicyFlag", "0");
        detail.put("deduction", "0");
        detail.put("zeroRateFlag", "");

        order.put("invoiceDetail", new JSONObject[]{detail});
        return order;
    }

    /**
     * 官方示例格式（标准字段）
     */
    private JSONObject buildOfficialFormatOrder() {
        JSONObject order = new JSONObject();
        order.put("orderNo", "TEST_OFFI_" + System.currentTimeMillis());
        order.put("invoiceDate", "2026-03-16 12:00:00");
        order.put("invoiceType", "1");
        order.put("invoiceLine", "p");
        order.put("listFlag", "0");
        order.put("naturalPersonFlag", "0");
        order.put("showCheckerType", "0");
        order.put("showAddressTelType", "0");
        order.put("showBankAccountType", "0");
        order.put("extensionNumber", "0");
        order.put("buyerName", "企业名称/个人");
        order.put("buyerTaxNum", "");
        order.put("buyerPhone", "15858585858");
        order.put("buyerTel", "");
        order.put("buyerAddress", "");
        order.put("buyerAccount", "");
        order.put("email", "test@xx.com");
        order.put("pushMode", "1");
        order.put("remark", "测试开票-官方格式");
        order.put("clerk", "张三");
        order.put("payee", "李四");
        order.put("checker", "王五");

        // 商品明细
        JSONObject detail = new JSONObject();
        detail.put("goodsCode", "1090511030000000000");
        detail.put("goodsName", "电脑");
        detail.put("specType", "y460");
        detail.put("unit", "台");
        detail.put("num", "1");
        detail.put("price", "1");
        detail.put("taxRate", "0.13");
        detail.put("withTaxFlag", "1");
        detail.put("taxExcludedAmount", "0.88");
        detail.put("tax", "0.12");
        detail.put("taxIncludedAmount", "1");
        detail.put("invoiceLineProperty", "0");
        detail.put("favouredPolicyFlag", "0");
        detail.put("zeroRateFlag", "0");
        detail.put("deduction", "0");

        order.put("invoiceDetail", new JSONObject[]{detail});
        return order;
    }

    /**
     * 航信NEW格式（完整字段）
     */
    private JSONObject buildHangxinFormatOrder() {
        JSONObject order = new JSONObject();
        order.put("orderNo", "TEST_HX_" + System.currentTimeMillis());
        order.put("invoiceDate", "2026-03-16 12:00:00");
        order.put("invoiceType", "1");
        order.put("invoiceLine", "pc");
        order.put("listFlag", "0");
        order.put("naturalPersonFlag", "0");
        order.put("showCheckerType", "1");
        order.put("showBankAccountType", "2");

        // 销方完整信息
        order.put("salerTel", "0512-88888888");
        order.put("salerAddress", "江苏省苏州市测试地址");
        order.put("salerAccount", "中国工商银行 1234567890");

        // 购方信息
        order.put("buyerName", "个人");
        order.put("buyerTaxNum", "");
        order.put("buyerPhone", "18862461564");
        order.put("email", "test@qq.com");
        order.put("pushMode", "2");
        order.put("remark", "测试开票-航信NEW格式");

        // 开票人信息
        order.put("clerk", "测试开票人");
        order.put("payee", "测试收款人");
        order.put("checker", "测试复核人");

        // 商品明细
        JSONObject detail = new JSONObject();
        detail.put("goodsCode", "1040201990000000000");
        detail.put("goodsName", "测试商品");
        detail.put("unit", "件");
        detail.put("num", "1");
        detail.put("price", "359");
        detail.put("taxRate", "0.13");
        detail.put("withTaxFlag", "1");
        detail.put("taxExcludedAmount", "317.7");
        detail.put("tax", "41.3");
        detail.put("taxIncludedAmount", "359");
        detail.put("invoiceLineProperty", "0");
        detail.put("favouredPolicyFlag", "0");
        detail.put("deduction", "0");
        detail.put("zeroRateFlag", "0");

        order.put("invoiceDetail", new JSONObject[]{detail});
        return order;
    }
}
