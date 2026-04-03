-- 洽谈带看集成：新增 9 个字段
ALTER TABLE `merchant_negotiation`
  ADD COLUMN `negotiation_round` varchar(20) DEFAULT NULL COMMENT '洽谈轮次：FIRST初次/SECOND二次/FINAL最终' AFTER `negotiation_type`,
  ADD COLUMN `location_type` varchar(20) DEFAULT NULL COMMENT '地点类型：ON_SITE现场/MEETING_ROOM会议室/OTHER其他' AFTER `location`,
  ADD COLUMN `viewing_asset_ids` text DEFAULT NULL COMMENT '带看铺位ID列表（JSON数组）' AFTER `location_type`,
  ADD COLUMN `viewing_result` varchar(20) DEFAULT NULL COMMENT '带看结果：VERY_INTERESTED非常有意向/GENERAL一般/NOT_INTERESTED无意向' AFTER `viewing_asset_ids`,
  ADD COLUMN `site_evaluation` text DEFAULT NULL COMMENT '商户现场评价（位置、面积、工程条件）' AFTER `viewing_result`,
  ADD COLUMN `viewing_remark` varchar(500) DEFAULT NULL COMMENT '带看备注' AFTER `site_evaluation`,
  ADD COLUMN `our_offer` text DEFAULT NULL COMMENT '我方报价' AFTER `proposed_solution`,
  ADD COLUMN `disputes` text DEFAULT NULL COMMENT '分歧点' AFTER `our_offer`,
  ADD COLUMN `agreement_status` varchar(20) DEFAULT NULL COMMENT '达成情况：NONE未达成/PRELIMINARY初步达成/FULL完全达成' AFTER `disputes`;
