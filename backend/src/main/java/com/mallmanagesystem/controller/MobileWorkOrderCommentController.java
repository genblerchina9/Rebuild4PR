package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.PageResult;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.WorkOrderComment;
import com.mallmanagesystem.service.IWorkOrderCommentService;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 移动端工单评论接口
 *
 * @author system
 * @since 2026-03-09
 */
@Slf4j
@RestController
@RequestMapping("/mobile/wo")
@RequiredArgsConstructor
public class MobileWorkOrderCommentController {

    private final IWorkOrderCommentService commentService;

    /**
     * 获取工单评论列表
     *
     * @param orderId 工单ID
     * @return 评论列表
     */
    @GetMapping("/{id}/comments")
    public Result<List<WorkOrderComment>> getComments(@PathVariable("id") @NotNull Long orderId) {
        try {
                List<WorkOrderComment> comments = commentService.getCommentsByOrderId(orderId);
                return Result.success(comments);
            } catch (Exception e) {
                log.error("获取工单评论失败, orderId={}", orderId, e);
                return Result.error("获取评论失败");
            }
    }

    /**
     * 添加工单评论
     *
     * @param orderId 工单ID
     * @param dto    评论内容
     * @return 新增的评论
     */
    @PostMapping("/{id}/comment")
    @Log(module = "工单管理", function = "添加评论", description = "添加工单评论",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<WorkOrderComment> addComment(
            @PathVariable("id") @NotNull Long orderId,
            @Valid @RequestBody CommentDTO dto) {
        try {
                // 验证内容不为空
                if (dto.getContent() == null || dto.getContent().trim().isEmpty()) {
                    return Result.error("评论内容不能为空");
                }

                WorkOrderComment comment = commentService.addComment(
                        orderId,
                        dto.getContent().trim(),
                        dto.getImages()
                );
                return Result.success(comment);
            } catch (Exception e) {
                log.error("添加工单评论失败, orderId={}", orderId, e);
                return Result.error(e.getMessage());
            }
    }

    /**
     * 评论DTO
     */
    @lombok.Data
    public static class CommentDTO {
        @NotBlank(message = "评论内容不能为空")
        private String content;

        /** 图片JSON数组 */
        private String images;
    }
}
