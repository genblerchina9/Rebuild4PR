# TODO — 采购入库单据改造

> 创建: 2026-05-07

## 待办事项

### 1. 重启后端服务并验证
```bash
powershell -Command "Get-Process java | Stop-Process -Force"
rm -rf backend/target
cd backend && mvn compile -q && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &
```
等待15秒后 curl 验证：
```bash
curl http://localhost:9092/self/inbound/page?pageNum=1&pageSize=10
```

### 2. 前端联调验证
启动 dev server 后访问 `http://localhost:5003/self-management/purchase/inbound-list`：
- [ ] 列表页加载正常
- [ ] 新增入库单 → 保存草稿
- [ ] 编辑入库单 → 修改明细
- [ ] 提交审核（DRAFT→APPROVED）
- [ ] 确认收货（APPROVED→CONFIRMED）→ 检查库存是否更新
- [ ] 取消（APPROVED→CANCELLED）

### 3. 后续改造（本次不做）
- [ ] 采购订单页面改造（参考本次模式）
- [ ] 销售出库页面改造
- [ ] 导入Excel功能实现
- [ ] 导出功能实现
- [ ] 工作流审批集成

### 4. 权限配置
需确认 sys_menu 中采购入库的按钮权限已配置：
- `self:inbound:create`
- `self:inbound:edit`（含提交审核、确认收货、取消）
- `self:inbound:delete`
- `self:inbound:list`
