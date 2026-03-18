package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.TaxClassifyCode;

import java.util.List;

/**
 * 税收分类编码 Service
 *
 * @author system
 * @version 1.0.0
 * @since 2026-03-18
 */
public interface ITaxClassifyCodeService extends IService<TaxClassifyCode> {

    /**
     * 获取所有末级税收分类编码
     *
     * @return 末级税收分类编码列表
     */
    List<TaxClassifyCode> listLeafCodes();

    /**
     * 根据编码获取税收分类信息
     *
     * @param code 税收分类编码
     * @return 税收分类信息
     */
    TaxClassifyCode getByCode(String code);
}
