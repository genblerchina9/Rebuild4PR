package com.mallmanagesystem.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.mallmanagesystem.entity.WorkOrderComment;

import java.util.List;

/**
 * 工单评论 Service 接口
 *
 * @author system
 * @since 2026-03-09
 */
public interface IWorkOrderCommentService extends IService<WorkOrderComment> {

    /**
     * 根据工单ID获取评论列表
     *
     * @param orderId 工单ID
     * @return 评论列表
     */
    List<WorkOrderComment> getCommentsByOrderId(Long orderId);

    /**
     * 添加评论
     *
     * @param orderId   工单ID
     * @param content   评论内容
     * @param images    图片JSON数组
     * @return 新增的评论
     */
    WorkOrderComment addComment(Long orderId, String content, String images);
}
