package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.SysPayInstrument;

import java.util.List;

/**
 * 支付工具Service接口
 */
public interface ISysPayInstrumentService extends IService<SysPayInstrument> {

    List<SysPayInstrument> getActiveList();

    SysPayInstrument getInstrumentById(Long id);

    boolean createInstrument(SysPayInstrument instrument);

    boolean updateInstrument(SysPayInstrument instrument);

    boolean deleteInstrument(Long id);

    boolean updateStatus(Long id, Integer status);

    boolean checkCodeExists(String instrumentCode, Long excludeId);
}
