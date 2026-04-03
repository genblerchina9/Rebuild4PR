package com.mallmanagesystem.voucher.adapter.nc;

import com.mallmanagesystem.voucher.core.model.ErpPushResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

/**
 * 解析NC服务器返回的XML响应
 *
 * 成功响应格式：
 * <ufinterface successful="Y">
 *   <sendresult>
 *     <resultcode>0</resultcode>
 *     <resultdescription>成功</resultdescription>
 *     <content>凭证号</content>
 *   </sendresult>
 * </ufinterface>
 *
 * 失败响应格式：
 * <ufinterface successful="N">
 *   <sendresult>
 *     <resultcode>1</resultcode>
 *     <resultdescription>错误原因</resultdescription>
 *   </sendresult>
 * </ufinterface>
 *
 * 或简单的文本格式：
 * errormessage:错误原因
 */
@Slf4j
@Component
public class NcResponseParser {

    /**
     * 解析NC返回的原始响应
     *
     * @param rawResponse NC服务器原始返回
     * @return 解析后的推送结果
     */
    public ErpPushResult parse(String rawResponse) {
        if (rawResponse == null || rawResponse.trim().isEmpty()) {
            return ErpPushResult.fail("EMPTY_RESPONSE", "NC服务器返回空响应");
        }

        String trimmed = rawResponse.trim();

        // 处理简单文本错误格式：errormessage:xxx
        if (trimmed.startsWith("errormessage:")) {
            String errorMsg = trimmed.substring("errormessage:".length());
            log.error("NC服务器返回错误: {}", errorMsg);
            return ErpPushResult.fail("NC_ERROR", "NC服务器连接失败：" + errorMsg);
        }

        // 尝试XML解析
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(new InputSource(new StringReader(trimmed)));
            doc.getDocumentElement().normalize();

            Element root = doc.getDocumentElement();
            if (!"ufinterface".equalsIgnoreCase(root.getTagName())) {
                return ErpPushResult.fail("INVALID_FORMAT", "NC返回数据格式错误，缺少ufinterface节点");
            }

            String successful = root.getAttribute("successful");

            // 获取sendresult节点
            String resultCode = "";
            String resultDescription = "";
            String voucherNo = "";

            NodeList sendResultList = root.getElementsByTagName("sendresult");
            if (sendResultList.getLength() > 0) {
                Element sendResult = (Element) sendResultList.item(0);

                resultCode = getTagValue(sendResult, "resultcode");
                resultDescription = getTagValue(sendResult, "resultdescription");
                voucherNo = getTagValue(sendResult, "content");

                // content可能为空，尝试从resultdescription中提取凭证号
                if (voucherNo == null || voucherNo.isEmpty()) {
                    voucherNo = "";
                }
            }

            if ("Y".equalsIgnoreCase(successful)) {
                log.info("NC凭证推送成功，凭证号: {}", voucherNo);
                ErpPushResult result = ErpPushResult.success(voucherNo, resultDescription);
                result.setRawResponse(rawResponse);
                return result;
            } else {
                log.error("NC凭证推送失败，code: {}, 原因: {}", resultCode, resultDescription);
                ErpPushResult result = ErpPushResult.fail(resultCode, resultDescription);
                result.setRawResponse(rawResponse);
                return result;
            }

        } catch (Exception e) {
            log.error("解析NC返回XML失败，原始响应: {}", rawResponse, e);
            return ErpPushResult.fail("PARSE_ERROR", "解析NC返回XML失败: " + e.getMessage());
        }
    }

    /**
     * 获取XML元素下指定标签的文本内容
     */
    private String getTagValue(Element parent, String tagName) {
        NodeList nodeList = parent.getElementsByTagName(tagName);
        if (nodeList.getLength() > 0) {
            String textContent = nodeList.item(0).getTextContent();
            return textContent != null ? textContent.trim() : "";
        }
        return "";
    }
}
