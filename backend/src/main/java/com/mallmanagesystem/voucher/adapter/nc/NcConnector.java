package com.mallmanagesystem.voucher.adapter.nc;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * NC服务器HTTP通信连接器
 * 负责将XML报文通过HTTP POST发送到NC服务器，并返回原始响应字符串。
 */
@Slf4j
@Component
public class NcConnector {

    private final NcConfig ncConfig;
    private final RestTemplate restTemplate;

    public NcConnector(NcConfig ncConfig) {
        this.ncConfig = ncConfig;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(ncConfig.getConnectTimeout());
        factory.setReadTimeout(ncConfig.getReadTimeout());
        this.restTemplate = new RestTemplate(factory);
    }

    /**
     * 发送XML到NC服务器
     *
     * @param xmlString 已格式化的XML报文
     * @return NC服务器的原始响应字符串
     */
    public String send(String xmlString) {
        String url = buildUrl();
        log.info("发送凭证到NC服务器: {}", url);
        log.debug("发送XML内容:\n{}", xmlString);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(new MediaType("text", "xml",
                    java.nio.charset.Charset.forName(ncConfig.getCharset())));
            headers.set("Accept", "text/xml");

            HttpEntity<String> entity = new HttpEntity<String>(xmlString, headers);
            String response = restTemplate.postForObject(url, entity, String.class);

            log.info("NC服务器返回: {}", response);
            return response;
        } catch (Exception e) {
            log.error("调用NC服务器失败: {}", e.getMessage(), e);
            return "errormessage:" + e.getMessage();
        }
    }

    /**
     * 构建完整的NC服务请求URL
     */
    private String buildUrl() {
        String serverUrl = ncConfig.getServerUrl();
        String apiPath = ncConfig.getApiPath();
        if (serverUrl.endsWith("/") && apiPath.startsWith("/")) {
            return serverUrl + apiPath.substring(1);
        }
        if (!serverUrl.endsWith("/") && !apiPath.startsWith("/")) {
            return serverUrl + "/" + apiPath;
        }
        return serverUrl + apiPath;
    }
}
