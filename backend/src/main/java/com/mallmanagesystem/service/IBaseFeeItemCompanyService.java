package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.BaseFeeItemCompany;

import java.util.List;
import java.util.Map;

public interface IBaseFeeItemCompanyService extends IService<BaseFeeItemCompany> {

    /**
     * 根据组织ID获取所有费用项的默认收费主体绑定
     * @return key=feeItemId, value=signCompanyId
     */
    Map<Long, Long> getDefaultCompanyMap(Long orgId);

    /**
     * 根据费用项ID获取所有组织的绑定
     * @return list of bindings
     */
    List<BaseFeeItemCompany> getByFeeItemId(Long feeItemId);

    /**
     * 批量保存费用项-收费主体绑定
     */
    void batchSave(Long orgId, List<BaseFeeItemCompany> bindings);

    /**
     * 保存单个费用项跨组织的绑定（按feeItemId覆盖）
     */
    void saveByFeeItemId(Long feeItemId, List<BaseFeeItemCompany> bindings);
}
