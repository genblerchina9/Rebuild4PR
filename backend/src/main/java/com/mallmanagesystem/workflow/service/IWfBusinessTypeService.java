package com.mallmanagesystem.workflow.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.workflow.entity.WfBusinessType;

import java.util.List;

/**
 * 工作流业务类型字典Service接口
 *
 * @author system
 * @version 1.0.0
 */
public interface IWfBusinessTypeService extends IService<WfBusinessType> {

    /**
     * 查询所有启用的业务类型
     */
    List<WfBusinessType> listAllActive();

    /**
     * 根据 typeCode 获取父级编码（从缓存查找）
     *
     * @param typeCode 业务类型编码
     * @return 父级编码，如无则返回 null
     */
    String getParentCode(String typeCode);

    /**
     * 刷新缓存
     */
    void refreshCache();
}
