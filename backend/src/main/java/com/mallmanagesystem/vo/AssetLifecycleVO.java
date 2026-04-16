package com.mallmanagesystem.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 资产生命周期VO
 *
 * @author system
 * @version 1.0.0
 * @since 2026-02-02
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetLifecycleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 当前所处阶段编码
     * 例如: POLICY_SETTING, NEGOTIATION, INTENTION, FORMAL_PLACEMENT, CONTRACT_SIGNED
     */
    private String currentStage;

    /**
     * 6个阶段的状态列表
     */
    private List<LifecycleStageVO> stages;
}
