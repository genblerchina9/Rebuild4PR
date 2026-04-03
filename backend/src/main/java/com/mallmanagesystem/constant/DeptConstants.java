package com.mallmanagesystem.constant;

/**
 * 部门编码级次常量配置
 * 每级编码位数从第1级开始定义，例如 [2, 2, 2, 2, 2, 3] 表示最多6级：
 * 第1级2位， 第2级2位, ..., 第6级3位
 */
public class DeptConstants {

    /**
     * 每级部门编码位数（从第1级开始)
     */
    public static final int[] DEPT_CODE_LEVEL_LENGTHS = {2, 2, 2, 2, 2, 3};

    /**
     * 最大部门层级
     */
    public static final int MAX_DEPT_LEVEL = DEPT_CODE_LEVEL_LENGTHS.length;

    private DeptConstants() {
    }
}
