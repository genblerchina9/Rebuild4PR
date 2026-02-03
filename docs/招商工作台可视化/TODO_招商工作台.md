# 待办事项清单 - 招商工作台可视化

## 🔴 必须完成的配置（部署前）

### 1. 数据库配置 ⭐⭐⭐
**优先级**: 必须
**预计时间**: 5分钟

```bash
# 连接数据库
mysql -u root -p

# 执行菜单配置SQL
source D:/Rebuild4PR/database/sql/50_merchant_workbench_menu.sql

# 执行索引优化SQL
source D:/Rebuild4PR/database/sql/51_merchant_workbench_indexes.sql

# 验证
USE mall_manage_system;
SELECT * FROM sys_menu WHERE menu_name = '招商工作台';
```

**说明**: 必须执行这两个SQL脚本，否则菜单不显示且性能较差

---

### 2. 权限分配 ⭐⭐⭐
**优先级**: 必须
**预计时间**: 3分钟

**操作步骤**:
1. 登录系统管理后台
2. 进入"系统管理" → "角色管理"
3. 选择需要使用工作台的角色（如"招商主管"）
4. 点击"权限分配"
5. 勾选以下权限：
   - ✅ 招商工作台（查看）
   - ✅ 图层-基础信息
   - ✅ 图层-招商规划
   - ✅ 图层-招商进度
   - ✅ 快速创建意向
6. 保存

**说明**: 不分配权限将无法访问工作台

---

### 3. 后端重新编译 ⭐⭐
**优先级**: 必须
**预计时间**: 2分钟

```bash
cd D:/Rebuild4PR/backend
mvn clean compile -DskipTests
mvn spring-boot:run
```

**说明**: 新增的代码需要重新编译才能生效

---

### 4. 前端重新启动 ⭐⭐
**优先级**: 必须
**预计时间**: 1分钟

```bash
cd D:/Rebuild4PR/frontend
npm install  # 首次可能需要
npm run dev
```

**说明**: 新增的路由和组件需要重启前端服务

---

## 🟡 需要修复的问题（功能完善）

### 5. 接入真实楼层数据 ⭐⭐
**优先级**: 高
**预计时间**: 30分钟

**当前状态**: LayerToolbar.vue中使用模拟数据
```javascript
// 当前代码（模拟）
const floorOptions = ref([
  { id: 1, name: '1楼' },
  { id: 2, name: '2楼' },
  { id: 3, name: '3楼' }
])
```

**需要修改**:
1. 创建API接口：`frontend/src/api/asset/floor.js`
2. 调用后端API：`GET /asset/floor/list`
3. 更新LayerToolbar.vue：
```javascript
import { getFloorList } from '@/api/asset/floor'

onMounted(async () => {
  const res = await getFloorList()
  floorOptions.value = res.data
})
```

**文件位置**: `frontend/src/views/merchant/workbench/components/LayerToolbar.vue:56-60`

---

### 6. 接入真实商户数据 ⭐⭐
**优先级**: 高
**预计时间**: 30分钟

**当前状态**: QuickIntentionDialog.vue中使用模拟数据
```javascript
// 当前代码（模拟）
const merchantOptions = ref([
  { id: 1, name: '测试商户A' },
  { id: 2, name: '测试商户B' }
])
```

**需要修改**:
1. 创建API接口：`frontend/src/api/merchant/info.js`
2. 调用后端API：`GET /merchant/info/list`
3. 更新QuickIntentionDialog.vue：
```javascript
import { getMerchantList } from '@/api/merchant/info'

onMounted(async () => {
  const res = await getMerchantList()
  merchantOptions.value = res.data
})
```

**文件位置**: `frontend/src/views/merchant/workbench/components/QuickIntentionDialog.vue:51-54`

---

### 7. 实现阶段完成时间记录 ⭐
**优先级**: 中
**预计时间**: 2小时

**当前状态**: getStageCompletedTime()返回null

**需要实现**:
1. 数据库新增表（可选）：
```sql
CREATE TABLE merchant_lifecycle_log (
  id BIGINT PRIMARY KEY,
  asset_id BIGINT NOT NULL COMMENT '资产ID',
  stage_key VARCHAR(50) NOT NULL COMMENT '阶段编码',
  completed_time DATETIME NOT NULL COMMENT '完成时间',
  completed_by VARCHAR(64) COMMENT '完成人',
  remark VARCHAR(500) COMMENT '备注'
);
```

2. 修改Service实现：
```java
private LocalDateTime getStageCompletedTime(AssetMerchantDetailVO detail, String stageKey) {
    // 查询lifecycle_log表
    return lifecycleLogMapper.selectCompletedTime(detail.getId(), stageKey);
}
```

**文件位置**: `backend/src/main/java/com/mallmanagesystem/service/impl/MerchantWorkbenchServiceImpl.java:202`

---

## 🟢 后续优化项（可选）

### 8. 添加单元测试 ⭐
**优先级**: 中
**预计时间**: 4小时

**需要测试的类**:
- MerchantWorkbenchServiceImpl
  - calculateCurrentStage()
  - buildLifecycleStages()
- MerchantWorkbenchController
  - getFloorData()
  - quickCreateIntention()

**参考文件**: 其他Service的测试类

---

### 9. 添加集成测试 ⭐
**优先级**: 中
**预计时间**: 2小时

**测试场景**:
- 图层切换流程
- 资产点击流程
- 快速创建意向流程

---

### 10. 实现经营状况图层 ⭐
**优先级**: 低（预留功能）
**预计时间**: 8小时

**需要实现**:
1. 接入POS系统或手工录入营业额
2. 修改SQL增加经营状况判断逻辑
3. 更新前端图例配置

---

### 11. 性能优化 ⭐
**优先级**: 低
**预计时间**: 4小时

**优化点**:
- Canvas渲染优化（分批渲染）
- SQL查询优化（分步查询）
- 前端防抖优化（300ms）
- Redis缓存（可选）

---

### 12. 实现统计图表（阶段2功能） ⭐
**优先级**: 低
**预计时间**: 8小时

**需要实现**:
- 签约率饼图（ECharts）
- 业态分布饼图
- 出租率柱状图
- 租金趋势折线图

---

## 📋 快速启动检查清单

部署前请依次确认：

- [ ] 1. 执行菜单配置SQL
- [ ] 2. 执行索引优化SQL
- [ ] 3. 分配用户权限
- [ ] 4. 重新编译后端
- [ ] 5. 重启前端服务
- [ ] 6. 访问：http://localhost:5173/merchant/workbench
- [ ] 7. 选择楼层，查看资产
- [ ] 8. 切换图层，验证颜色变化
- [ ] 9. 点击资产，查看详情和生命周期
- [ ] 10. 测试快速创建意向功能

---

## 🆘 常见问题

### Q1: 菜单不显示？
**A**: 检查是否执行了菜单配置SQL，并分配了权限

### Q2: 图层切换没反应？
**A**: 检查浏览器控制台是否有权限错误，确认已分配图层权限

### Q3: 资产不显示？
**A**: 检查数据库中是否有楼层和资产数据

### Q4: 快速创建意向失败？
**A**: 检查是否有商户数据，以及是否分配了快速创建意向权限

### Q5: 页面报错？
**A**: 检查后端服务是否正常启动，查看控制台错误信息

---

## 📞 需要帮助？

如果遇到问题：
1. 检查本文档中的常见问题
2. 查看浏览器控制台错误信息
3. 查看后端日志
4. 检查数据库配置

**祝使用顺利！**

---

**最后更新**: 2026-02-02
