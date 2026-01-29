---
name: mysql-query
description: 通用MySQL数据库查询技能，替代不稳定的MCP工具，支持任意数据库的安全查询操作
version: 1.0.0
author: HB40 Team
tags: [database, mysql, query, sql]
allowed-tools: Read, Bash(python .claude/skills/mysql-query/scripts/query_executor.py *)
---

# MySQL查询技能

## 快速使用

```bash
# 默认数据库
python .claude/skills/mysql-query/scripts/query_executor.py \
  --sql="SELECT * FROM table_name LIMIT 10"
```

## 数据库配置

| 配置名 | 主机 | 用途 |
|--------|------|------|
| default | 123.166.61.97:6603 | 客户测试库 |

## 允许的操作

| 操作 | 说明 |
|------|------|
| SELECT | 数据查询 |
| SHOW TABLES/DATABASES | 显示列表 |
| DESCRIBE/SHOW COLUMNS | 表结构 |
| EXPLAIN | 执行计划 |

## 禁止的操作

INSERT, UPDATE, DELETE, DROP, CREATE, ALTER, TRUNCATE

## 常用查询示例

```bash
# 查看表结构
--sql="DESCRIBE adchanl.cm_card_info"

# 搜索表
--sql="SHOW TABLES LIKE '%CARD%'"

# 查询数据
--sql="SELECT * FROM adchanl.cm_card_info WHERE id = 1"
```

## 安全机制

1. **白名单验证** - 只允许SELECT/SHOW/DESCRIBE/EXPLAIN
2. **黑名单拦截** - 禁止INSERT/UPDATE/DELETE等危险操作
3. **多语句禁止** - 拒绝包含分号的多条SQL

---

*配置文件: config/databases.json*
