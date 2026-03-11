-- ============================================================
-- 微信用户信息扩展升级脚本
-- 功能：为 sys_user 表添加微信昵称和头像字段
-- 作者：system
-- 日期：2026-03-09
-- ============================================================

-- 添加微信昵称字段
ALTER TABLE sys_user
ADD COLUMN wx_nickname VARCHAR(64) DEFAULT NULL COMMENT '微信昵称'
AFTER wx_openid;

-- 添加微信头像字段
ALTER TABLE sys_user
ADD COLUMN wx_avatar VARCHAR(255) DEFAULT NULL COMMENT '微信头像URL'
AFTER wx_nickname;

-- 添加索引以提升查询性能
CREATE INDEX idx_sys_user_wx_nickname ON sys_user(wx_nickname);

-- 验证字段是否添加成功
SELECT
    COLUMN_NAME,
    COLUMN_TYPE,
    IS_NULLABLE,
    COLUMN_DEFAULT,
    COLUMN_COMMENT
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME = 'sys_user'
  AND COLUMN_NAME IN ('wx_openid', 'wx_nickname', 'wx_avatar')
ORDER BY ORDINAL_POSITION;
