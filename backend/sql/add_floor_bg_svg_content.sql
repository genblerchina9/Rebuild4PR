-- 为楼层表添加底图 SVG 内容字段
-- 用于存储楼层可视化底图（SVG 格式文本）

USE mall_manage_system;

ALTER TABLE `asset_floor`
ADD COLUMN `bg_svg_content` TEXT COMMENT '底图SVG内容（可视化底图）' AFTER `remark`;
