-- 微信小程序支持 - 用户表新增 wx_openid 字段
ALTER TABLE sys_user ADD COLUMN wx_openid VARCHAR(64) DEFAULT NULL COMMENT '微信小程序openid';
CREATE UNIQUE INDEX idx_sys_user_wx_openid ON sys_user(wx_openid);
