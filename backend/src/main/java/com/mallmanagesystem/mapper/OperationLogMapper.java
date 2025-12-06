package com.mallmanagesystem.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mallmanagesystem.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 操作日志Mapper接口
 *
 * @author system
 * @version 1.0.0
 * @since 2025-11-16
 */
@Mapper
public interface OperationLogMapper extends BaseMapper<SysOperationLog> {

    /**
     * 根据时间范围删除日志
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 删除数量
     */
    int deleteLogsByTime(@Param("beginTime") LocalDateTime beginTime,
                        @Param("endTime") LocalDateTime endTime);

    /**
     * 统计操作日志数量
     *
     * @param params 统计参数
     * @return 统计结果
     */
    Map<String, Object> countLogsByCondition(@Param("params") Map<String, Object> params);

    /**
     * 查询用户操作统计
     *
     * @param userId 用户ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 统计结果
     */
    Map<String, Object> getUserOperationStats(@Param("userId") Long userId,
                                             @Param("beginTime") LocalDateTime beginTime,
                                             @Param("endTime") LocalDateTime endTime);

    /**
     * 查询模块操作统计
     *
     * @param moduleName 模块名称
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 统计结果
     */
    Map<String, Object> getModuleOperationStats(@Param("moduleName") String moduleName,
                                               @Param("beginTime") LocalDateTime beginTime,
                                               @Param("endTime") LocalDateTime endTime);

    /**
     * 查询热门操作
     *
     * @param limit 限制数量
     * @return 操作统计列表
     */
    List<Map<String, Object>> getTopOperations(@Param("limit") Integer limit);

    /**
     * 查询热门用户
     *
     * @param limit 限制数量
     * @return 用户统计列表
     */
    List<Map<String, Object>> getTopUsers(@Param("limit") Integer limit);

    /**
     * 查询错误操作统计
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 错误统计列表
     */
    List<Map<String, Object>> getErrorOperations(@Param("beginTime") LocalDateTime beginTime,
                                                @Param("endTime") LocalDateTime endTime);

    /**
     * 根据业务类型统计
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 业务类型统计
     */
    List<Map<String, Object>> getBusinessTypeStats(@Param("beginTime") LocalDateTime beginTime,
                                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 查询时间段操作趋势
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @param interval 时间间隔（hour/day/week/month）
     * @return 趋势数据
     */
    List<Map<String, Object>> getOperationTrend(@Param("beginTime") LocalDateTime beginTime,
                                              @Param("endTime") LocalDateTime endTime,
                                              @Param("interval") String interval);

    /**
     * 根据IP查询操作记录
     *
     * @param operationIp 操作IP
     * @param limit 限制数量
     * @return 操作记录列表
     */
    List<SysOperationLog> getLogsByIp(@Param("operationIp") String operationIp,
                                     @Param("limit") Integer limit);

    /**
     * 检查是否存在重复操作
     *
     * @param userId 用户ID
     * @param operationType 操作类型
     * @param params 操作参数
     * @param timeWindow 时间窗口（秒）
     * @return 是否存在
     */
    boolean checkDuplicateOperation(@Param("userId") Long userId,
                                   @Param("operationType") String operationType,
                                   @Param("params") String params,
                                   @Param("timeWindow") Integer timeWindow);

    /**
     * 查询异常操作模式
     *
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 异常操作列表
     */
    List<Map<String, Object>> getAbnormalOperations(@Param("beginTime") LocalDateTime beginTime,
                                                   @Param("endTime") LocalDateTime endTime);

    /**
     * 查询用户操作时间分布
     *
     * @param userId 用户ID
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 时间分布统计
     */
    List<Map<String, Object>> getUserOperationTimeDistribution(@Param("userId") Long userId,
                                                              @Param("beginTime") LocalDateTime beginTime,
                                                              @Param("endTime") LocalDateTime endTime);

    /**
     * 查询模块操作响应时间统计
     *
     * @param moduleName 模块名称
     * @param beginTime 开始时间
     * @param endTime 结束时间
     * @return 响应时间统计
     */
    Map<String, Object> getModuleResponseTimeStats(@Param("moduleName") String moduleName,
                                                  @Param("beginTime") LocalDateTime beginTime,
                                                  @Param("endTime") LocalDateTime endTime);
}