package com.mallmanagesystem.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.workflow.entity.WfBusinessType;
import com.mallmanagesystem.workflow.mapper.WfBusinessTypeMapper;
import com.mallmanagesystem.workflow.service.IWfBusinessTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 工作流业务类型字典Service实现类
 * <p>
 * 启动时加载到本地缓存，提供高性能的业务类型查询。
 * </p>
 *
 * @author system
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfBusinessTypeServiceImpl extends ServiceImpl<WfBusinessTypeMapper, WfBusinessType>
        implements IWfBusinessTypeService {

    private final WfBusinessTypeMapper wfBusinessTypeMapper;

    /**
     * 缓存：typeCode -> WfBusinessType
     */
    private final ConcurrentHashMap<String, WfBusinessType> cacheMap = new ConcurrentHashMap<>();

    /**
     * 缓存：完整列表
     */
    private volatile List<WfBusinessType> cachedList = Collections.emptyList();

    @PostConstruct
    public void init() {
        refreshCache();
    }

    @Override
    public List<WfBusinessType> listAllActive() {
        if (cachedList.isEmpty()) {
            refreshCache();
        }
        return cachedList;
    }

    @Override
    public String getParentCode(String typeCode) {
        if (typeCode == null) {
            return null;
        }
        WfBusinessType type = cacheMap.get(typeCode);
        if (type != null) {
            return type.getParentCode();
        }
        // 缓存未命中，尝试刷新后再查
        refreshCache();
        type = cacheMap.get(typeCode);
        return type != null ? type.getParentCode() : null;
    }

    @Override
    public void refreshCache() {
        try {
            List<WfBusinessType> list = wfBusinessTypeMapper.selectAllActive();
            if (list == null) {
                list = Collections.emptyList();
            }
            ConcurrentHashMap<String, WfBusinessType> newMap = new ConcurrentHashMap<>();
            for (WfBusinessType item : list) {
                newMap.put(item.getTypeCode(), item);
            }
            this.cacheMap.clear();
            this.cacheMap.putAll(newMap);
            this.cachedList = Collections.unmodifiableList(list);
            log.info("工作流业务类型缓存刷新完成，共 {} 条", list.size());
        } catch (Exception e) {
            log.error("刷新工作流业务类型缓存失败", e);
        }
    }
}
