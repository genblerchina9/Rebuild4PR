# 招商规划功能完善 - 验收文档

## 完成时间
2026-02-14

## 实现概述

实现了**自上而下**的业态规划模式中的**L2 楼层级配比**功能，完善了整体招商规划体系。

## 已完成内容

### 1. 数据库层 (P0)

| 文件 | 说明 |
|-----|------|
| `backend/src/main/resources/sql/22_floor_business_ratio.sql` | 楼层业态配比表DDL |

**表结构**：`floor_business_ratio`
- 基础字段：floor_id, business_type_id, year
- 规划指标：target_ratio, min_ratio, max_ratio
- 实际统计：current_ratio, current_area, current_count
- 索引：idx_floor_year, idx_business_type

### 2. 后端接口 (P0)

| 文件 | 说明 |
|-----|------|
| `entity/FloorBusinessRatio.java` | 实体类 |
| `mapper/FloorBusinessRatioMapper.java` | Mapper接口 |
| `mapper/FloorBusinessRatioMapper.xml` | SQL映射 |
| `service/IFloorBusinessRatioService.java` | Service接口 |
| `service/impl/FloorBusinessRatioServiceImpl.java` | Service实现 |
| `controller/FloorBusinessRatioController.java` | REST接口 |

**API接口**：
- `GET /merchant/floor-ratio/list/{floorId}` - 获取楼层业态配比
- `POST /merchant/floor-ratio/batch-save` - 批量保存
- `POST /merchant/floor-ratio/init/{floorId}` - 初始化配比
- `POST /merchant/floor-ratio/refresh/{floorId}` - 刷新实际占比
- `POST /merchant/floor-ratio/reset/{floorId}` - 重置为平均分配

### 3. 前端界面 (P0)

| 文件 | 说明 |
|-----|------|
| `frontend/src/api/merchant/floorRatio.js` | API封装 |
| `frontend/src/views/merchant/workbench/components/BusinessPlanningPanel.vue` | 业态规划面板 |

**面板功能**：
- 项目级/楼层级Tab切换
- 配比表格编辑（目标、最低、最高、实际、偏差）
- 偏差超限警告样式
- 批量保存、刷新统计、重置功能
- 汇总信息展示

### 4. 工作台集成 (P1)

| 文件 | 修改内容 |
|-----|---------|
| `index.vue` | 添加面板Tab切换，集成BusinessPlanningPanel |
| `MerchantPanel.vue` | 支持hideHeader属性 |
| `LayerToolbar.vue` | 添加"业态规划"快捷按钮 |

## 验证结果

### 编译验证
- ✅ 后端编译通过（`mvn compile`）
- ✅ 前端编译通过（`npm run build`）

### 待执行
- ⏳ 数据库表创建（需手动执行SQL脚本）
- ⏳ 功能测试（需启动服务后验证）

## 使用说明

### 1. 创建数据库表
```bash
# 连接数据库后执行
source backend/src/main/resources/sql/22_floor_business_ratio.sql
```

### 2. 使用业态规划功能
1. 打开招商工作台
2. 点击工具栏"业态规划"按钮
3. 右侧面板切换到"业态规划"Tab
4. 编辑各业态的目标占比
5. 点击"保存"按钮

### 3. 功能说明
- **初始化配比**：自动为楼层创建所有一级业态的配比记录
- **从项目级复制**：初始化时可选择复制项目级配比设置
- **偏差警告**：实际占比超出[最低,最高]范围时显示红色警告
- **刷新统计**：重新计算楼层各业态的实际占比（待实现统计逻辑）

## 后续TODO

1. **统计逻辑实现**
   - `refreshCurrentRatio` 方法中实现铺位业态统计
   - 级联更新项目级统计

2. **项目级配比前端**
   - BusinessPlanningPanel 中"项目级配比"Tab功能

3. **数据联动**
   - 铺位业态变更后自动触发统计刷新
