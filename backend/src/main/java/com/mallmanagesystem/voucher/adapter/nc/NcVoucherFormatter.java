package com.mallmanagesystem.voucher.adapter.nc;

import com.mallmanagesystem.voucher.core.model.AuxiliaryEntry;
import com.mallmanagesystem.voucher.core.model.CashFlowEntry;
import com.mallmanagesystem.voucher.core.model.VoucherData;
import com.mallmanagesystem.voucher.core.model.VoucherEntry;
import com.mallmanagesystem.voucher.core.model.VoucherHeader;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.StringWriter;
import java.math.BigDecimal;

/**
 * 将通用VoucherData格式化为NC ufinterface XML格式
 *
 * XML结构：
 * <ufinterface roottask="..." userid="..." ...>
 *   <voucher id="vc{id}">
 *     <voucher_head>
 *       <voucherkind>...</voucherkind>
 *       <year>...</year>
 *       <period>...</period>
 *       ...
 *       <details>
 *         <item>
 *           <detailindex>1</detailindex>
 *           <debitamount>100.00</debitamount>
 *           <creditamount>0.00</creditamount>
 *           <subject>1001</subject>
 *           <abstract>摘要</abstract>
 *           <ass>
 *             <item>
 *               <pk_Checktype>0001</pk_Checktype>
 *               <pk_Checkvalue>dept001</pk_Checkvalue>
 *             </item>
 *           </ass>
 *           <cashFlow>
 *             <item>
 *               <money>100.00</money>
 *               <pk_cashflow>01</pk_cashflow>
 *             </item>
 *           </cashFlow>
 *         </item>
 *       </details>
 *     </voucher_head>
 *   </voucher>
 * </ufinterface>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NcVoucherFormatter {

    private final NcConfig ncConfig;

    /**
     * 将VoucherData格式化为NC XML字符串
     *
     * @param voucherData 通用凭证数据
     * @return NC ufinterface格式的XML字符串
     */
    public String format(VoucherData voucherData) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.newDocument();
            doc.setXmlStandalone(true);

            // 根节点 ufinterface
            Element root = doc.createElement("ufinterface");
            root.setAttribute("roottask", ncConfig.getRootTask());
            root.setAttribute("userid", ncConfig.getUserid());
            root.setAttribute("password", ncConfig.getPassword());
            root.setAttribute("billioncorpcode", ncConfig.getBillionCorpCode());
            root.setAttribute("sender", ncConfig.getSender());
            root.setAttribute("receive", ncConfig.getReceive());
            root.setAttribute("billtype", ncConfig.getBillType());
            root.setAttribute("proc", ncConfig.getProc());
            root.setAttribute("operation", ncConfig.getOperation());
            doc.appendChild(root);

            // voucher节点
            Element voucher = doc.createElement("voucher");
            voucher.setAttribute("id", "vc" + System.currentTimeMillis());
            root.appendChild(voucher);

            // voucher_head节点
            Element voucherHead = doc.createElement("voucher_head");
            voucher.appendChild(voucherHead);

            VoucherHeader header = voucherData.getHeader();
            appendHeadField(doc, voucherHead, "voucherkind", header.getVoucherKind());
            appendHeadField(doc, voucherHead, "year", extractYear(header.getAccountingPeriod()));
            appendHeadField(doc, voucherHead, "period", extractPeriod(header.getAccountingPeriod()));
            appendHeadField(doc, voucherHead, "prepareddate", header.getVoucherDate());
            appendHeadField(doc, voucherHead, "pk_prepared", header.getMaker());
            appendHeadField(doc, voucherHead, "attachment", header.getAttachmentNum() != null
                    ? String.valueOf(header.getAttachmentNum()) : "0");
            appendHeadField(doc, voucherHead, "pk_corp", header.getCompanyCode());
            appendHeadField(doc, voucherHead, "pk_accountingbook", header.getBookCode());
            appendHeadField(doc, voucherHead, "memo", header.getMemo());

            // details节点（分录）
            Element details = doc.createElement("details");
            int detailIndex = 1;
            for (VoucherEntry entry : voucherData.getEntries()) {
                Element item = buildEntryItem(doc, entry, detailIndex);
                details.appendChild(item);
                detailIndex++;
            }
            voucherHead.appendChild(details);

            // 转为XML字符串
            String xmlStr = transformToString(doc);
            // 将编码声明从UTF-8改为NC要求的GB2312
            xmlStr = xmlStr.replace("encoding=\"UTF-8\"", "encoding=\"" + ncConfig.getCharset() + "\"");
            return xmlStr;
        } catch (Exception e) {
            log.error("格式化NC凭证XML失败", e);
            throw new RuntimeException("格式化NC凭证XML失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建单条分录 <item> 节点
     */
    private Element buildEntryItem(Document doc, VoucherEntry entry, int detailIndex) {
        Element item = doc.createElement("item");

        // 分录序号
        appendChildText(doc, item, "detailindex", String.valueOf(detailIndex));

        // 摘要
        appendChildText(doc, item, "abstract", entry.getSummary());

        // 科目
        appendChildText(doc, item, "subject", entry.getSubjectCode());

        // 借方金额
        appendChildText(doc, item, "debitamount", formatAmount(entry.getDebitAmount()));

        // 贷方金额
        appendChildText(doc, item, "creditamount", formatAmount(entry.getCreditAmount()));

        // 币种
        appendChildText(doc, item, "currency", entry.getCurrency());

        // 汇率
        appendChildText(doc, item, "exchangerate", formatAmount(entry.getExchangeRate()));

        // 辅助核算 <ass>
        if (!entry.getAuxiliaries().isEmpty()) {
            Element ass = doc.createElement("ass");
            for (AuxiliaryEntry aux : entry.getAuxiliaries()) {
                Element assItem = doc.createElement("item");
                Element checkType = doc.createElement("pk_Checktype");
                checkType.setTextContent(nullToEmpty(aux.getCheckTypeCode()));
                assItem.appendChild(checkType);
                Element checkValue = doc.createElement("pk_Checkvalue");
                checkValue.setTextContent(nullToEmpty(aux.getCheckValueCode()));
                assItem.appendChild(checkValue);
                ass.appendChild(assItem);
            }
            item.appendChild(ass);
        }

        // 现金流量 <cashFlow>
        if (!entry.getCashFlows().isEmpty()) {
            Element cashFlow = doc.createElement("cashFlow");
            for (CashFlowEntry cf : entry.getCashFlows()) {
                Element cfItem = doc.createElement("item");
                appendChildText(doc, cfItem, "money", formatAmount(cf.getAmount()));
                appendChildText(doc, cfItem, "moneymain", formatAmount(cf.getAmount()));
                appendChildText(doc, cfItem, "moneygroup", "");
                appendChildText(doc, cfItem, "moneyglobal", "");
                appendChildText(doc, cfItem, "pk_cashflow", nullToEmpty(cf.getCashFlowCode()));
                appendChildText(doc, cfItem, "pk_innercorp", "");
                cashFlow.appendChild(cfItem);
            }
            item.appendChild(cashFlow);
        }

        return item;
    }

    /**
     * 向voucher_head中追加一个子节点
     */
    private void appendHeadField(Document doc, Element parent, String tagName, String textContent) {
        Element elem = doc.createElement(tagName);
        if (textContent != null) {
            elem.setTextContent(textContent);
        }
        parent.appendChild(elem);
    }

    /**
     * 向父节点追加一个文本子节点
     */
    private void appendChildText(Document doc, Element parent, String tagName, String textContent) {
        Element elem = doc.createElement(tagName);
        if (textContent != null) {
            elem.setTextContent(textContent);
        }
        parent.appendChild(elem);
    }

    /**
     * 格式化金额，去除末尾多余小数位
     */
    private String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "0.00";
        }
        return amount.setScale(2, BigDecimal.ROUND_HALF_UP).toPlainString();
    }

    /**
     * 从会计期间字符串中提取年份
     * 期间格式可能为 "yyyy-MM" 或 "yyyyMM" 或 "yyyy"
     */
    private String extractYear(String accountingPeriod) {
        if (accountingPeriod == null || accountingPeriod.isEmpty()) {
            return "";
        }
        if (accountingPeriod.contains("-")) {
            return accountingPeriod.substring(0, 4);
        }
        if (accountingPeriod.length() >= 4) {
            return accountingPeriod.substring(0, 4);
        }
        return accountingPeriod;
    }

    /**
     * 从会计期间字符串中提取月份
     * 期间格式可能为 "yyyy-MM" 或 "yyyyMM"
     */
    private String extractPeriod(String accountingPeriod) {
        if (accountingPeriod == null || accountingPeriod.isEmpty()) {
            return "";
        }
        if (accountingPeriod.contains("-")) {
            String[] parts = accountingPeriod.split("-");
            if (parts.length >= 2) {
                return parts[1];
            }
        }
        if (accountingPeriod.length() >= 6) {
            return accountingPeriod.substring(4, 6);
        }
        return "";
    }

    /**
     * null转空字符串
     */
    private String nullToEmpty(String str) {
        return str != null ? str : "";
    }

    /**
     * 将Document转为XML字符串
     */
    private String transformToString(Document doc) throws Exception {
        TransformerFactory tf = TransformerFactory.newInstance();
        Transformer transformer = tf.newTransformer();
        transformer.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        StringWriter writer = new StringWriter();
        transformer.transform(new DOMSource(doc), new StreamResult(writer));
        return writer.toString();
    }
}
