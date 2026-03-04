package com.mallmanagesystem.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 分页响应结果封装
 *
 * @author System
 * @version 1.0.0
 * @since 2025-10-25
 */
@Data
public class PageResult<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 数据列表 */
    private List<T> records;

    /** 总记录数 */
    private int total;

    /** 每页记录数 */
    private int size;

    /** 当前页码 */
    private int current;

    /** 总页数 */
    private int pages;

    public PageResult() {
    }

    public PageResult(List<T> records, long total, long size, long current) {
        this.records = records;
        this.total = (int) total;
        this.size = (int) size;
        this.current = (int) current;
        this.pages = this.size > 0 ? (int) ((total + size - 1) / size) : 0;
    }

    /**
     * 创建分页结果
     */
    public static <T> PageResult<T> of(List<T> records, long total, long size, long current) {
        return new PageResult<>(records, total, size, current);
    }

    /**
     * 从MyBatis Plus IPage创建分页结果
     */
    public static <T> PageResult<T> of(IPage<T> page) {
        return new PageResult<>(page.getRecords(), page.getTotal(), page.getSize(), page.getCurrent());
    }

    /**
     * 创建空分页结果
     */
    public static <T> PageResult<T> empty() {
        return new PageResult<>(null, 0, 0, 0);
    }

}