package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 生命周期阶段VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifecycleStageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 阶段编码
     * 例如: POLICY_SETTING, NEGOTIATION, INTENTION, FORMAL_PLACEMENT, CONTRACT_SIGNED
     */
    private String stageKey;

    /**
     * 阶段名称
     * 例如: 招商政策制定
     */
    private String stageName;

    /**
     * 阶段描述
     * 例如: 制定铺位招商政策
     */
    private String stageDescription;

    /**
     * 阶段顺序
     */
    private Integer stageOrder;

    /**
     * 阶段状态（COMPLETED/IN_PROGRESS/PENDING）
     */
    private String status;

    /**
     * 完成时间（仅COMPLETED状态有值）
     */
    private LocalDateTime completedTime;

    /**
     * 完成人（仅COMPLETED状态有值）
     */
    private String completedBy;
}
