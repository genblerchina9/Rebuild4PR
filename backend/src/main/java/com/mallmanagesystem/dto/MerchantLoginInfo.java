package com.mallmanagesystem.dto;

import lombok.Data;

import java.util.List;

/**
 * 登录响应中的商户信息
 */
@Data
public class MerchantLoginInfo {

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 合同列表
     */
    private List<ContractInfo> contracts;

    @Data
    public static class ContractInfo {
        /**
         * 合同ID
         */
        private Long contractId;

        /**
         * 合同编号
         */
        private String contractNo;

        /**
         * 铺位ID
         */
        private Long assetId;

        /**
         * 铺位信息（多个用逗号分隔）
         */
        private String shops;

        /**
         * 总面积
         */
        private String area;

        /**
         * 合同状态
         */
        private String status;
    }
}
