package com.mallmanagesystem.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.entity.WorkOrderComment;
import com.mallmanagesystem.entity.WorkOrder;
import com.mallmanagesystem.mapper.WorkOrderCommentMapper;
import com.mallmanagesystem.mapper.WorkOrderMapper;
import com.mallmanagesystem.service.IWorkOrderCommentService;
import com.mallmanagesystem.util.SecurityUtils;
import com.mallmanagesystem.common.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 工单评论 Service 实现类
 *
 * @author system
 * @since 2026-03-09
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkOrderCommentServiceImpl extends ServiceImpl<WorkOrderCommentMapper, WorkOrderComment>
        implements IWorkOrderCommentService {

    private final WorkOrderMapper workOrderMapper;

    @Override
    public List<WorkOrderComment> getCommentsByOrderId(Long orderId) {
        LambdaQueryWrapper<WorkOrderComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WorkOrderComment::getOrderId, orderId)
              .eq(WorkOrderComment::getDeleted, 0)
              .orderByAsc(WorkOrderComment::getCreateTime);
        return list(wrapper);
    }

    @Override
    public WorkOrderComment addComment(Long orderId, String content, String images) {
        // 验证工单是否存在
        WorkOrder order = workOrderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("工单不存在");
        }

        // 获取当前用户信息
        Long userId = SecurityUtils.getCurrentUserId();
        String userName = SecurityUtils.getCurrentUsername();
        String avatar = null;
        String userType = "STAFF"; // 默认为员工

        // 判断用户类型：通过角色判断
        try {
            List<String> roles = SecurityUtils.getCurrentUserRoles();
            if (roles != null && roles.contains("merchant")) {
                userType = "MERCHANT";
            }
        } catch (Exception e) {
            // 忽略异常，使用默认值
        }

        // 创建评论
        WorkOrderComment comment = new WorkOrderComment();
        comment.setOrderId(orderId);
        comment.setUserId(userId);
        comment.setUserName(userName);
        comment.setAvatar(avatar);
        comment.setUserType(userType);
        comment.setContent(content);
        comment.setImages(images);
        comment.setCreateTime(LocalDateTime.now());
        comment.setDeleted(0);

        save(comment);

        log.info("工单评论添加成功, orderId={}, userId={}, userType={}", orderId, userId, userType);

        return comment;
    }
}
