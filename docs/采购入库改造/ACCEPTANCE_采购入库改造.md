# ACCEPTANCE — 采购入库单据改造

> 创建: 2026-05-06 | 更新: 2026-05-07

## 变更文件清单

### 新增文件
| 文件 | 说明 |
|------|------|
| database/sql/210_self_inbound_enhance_ddl.sql | DDL变更脚本（已执行） |
| frontend/src/views/self/purchase/InboundFormDialog.vue | 编辑弹窗组件 |
| frontend/src/views/self/purchase/ProductSelectDialog.vue | 商品选择弹窗 |
| docs/采购入库改造/ALIGNMENT_采购入库改造.md | 需求对齐文档 |
| docs/采购入库改造/CONSENSUS_采购入库改造.md | 共识文档 |
| docs/采购入库改造/DESIGN_采购入库改造.md | 设计文档 |
| docs/采购入库改造/TASK_采购入库改造.md | 任务拆分 |
| docs/prototype/采购入库原型.html | UI原型 |

### 修改文件
| 文件 | 变更 |
|------|------|
| SelfInbound.java | +14 字段 |
| SelfInboundItem.java | +7 字段 |
| SelfInboundDTO.java | +11 字段 |
| SelfInboundItemDTO.java | +7 字段 |
| SelfInboundQueryDTO.java | +3 字段 (orderType, storeId, 日期范围) |
| SelfInboundVO.java | +13 展示字段 |
| SelfInboundItemVO.java | +7 展示字段 |
| ISelfInboundService.java | +submit() 接口方法 |
| SelfInboundServiceImpl.java | 全面重写：含税计算、状态流转 DRAFT→APPROVED→CONFIRMED |
| SelfInboundController.java | +submit 端点 |
| InboundList.vue | 完全重写：7筛选、11列表格、4状态、动态操作 |
| frontend/src/api/self/index.js | +5 API 方法 |

## 验证结果

- [x] 后端 mvn compile 通过
- [x] 前端 vite build 通过
- [x] DDL 已执行，self_inbound 33列，self_inbound_item 21列
- [ ] 重启后端服务后功能联调（待执行）
- [ ] 前端页面验证（待执行）
