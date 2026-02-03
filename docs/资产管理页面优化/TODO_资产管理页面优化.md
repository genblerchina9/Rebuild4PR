# TODO - 资产管理页面优化

## 待测试事项

### 1. 功能测试
- [ ] 选择建筑物后楼层Tab正确加载
- [ ] 切换楼层后资产数据正确刷新
- [ ] 可视化视图正常显示资产
- [ ] 列表视图正常显示资产
- [ ] 视图切换功能正常
- [ ] 滚轮缩放功能正常
- [ ] Alt+拖拽平移功能正常
- [ ] 中键拖拽平移功能正常
- [ ] 绘制资产功能正常
- [ ] 列表添加资产功能正常
- [ ] 资产编辑功能正常
- [ ] 资产删除功能正常
- [ ] 楼层新增/编辑/删除功能正常

### 2. 兼容性测试
- [ ] Chrome 浏览器
- [ ] Firefox 浏览器
- [ ] Edge 浏览器
- [ ] 1920x1080 分辨率
- [ ] 1280x720 分辨率

## 可能需要的配置

### 1. 权限配置
如果使用权限指令，确保以下权限已配置：
- `asset:floor:create` - 新增楼层权限
- `asset:building:create` - 新增建筑物权限

### 2. API确认
确保后端API支持以下功能：
- `/asset/visualization/floor/{floorId}` - 获取楼层所有资产
- `/asset/building/{id}/floors` - 获取建筑物楼层列表
- 各资产类型的CRUD接口

## 已知限制

1. **楼层数量**: 如果楼层数量过多（>20），Tab可能需要滚动查看
2. **资产位置**: 通过列表添加的资产没有初始位置，需要在画布中手动拖动定位
3. **中键拖拽**: 部分笔记本触控板可能不支持中键点击

## 启动项目

```bash
# 进入前端目录
cd frontend

# 安装依赖（如未安装）
npm install

# 启动开发服务器
npm run dev
```

## 文件变更清单

以下文件已被修改或新增，请在代码审查时重点关注：

```
frontend/src/views/asset/
├── index.vue                    # 修改 - 两栏布局
└── components/
    ├── FloorTabSelector.vue     # 新增
    ├── AssetTable.vue           # 新增
    ├── AssetManagePanel.vue     # 新增
    ├── AssetVisual.vue          # 修改 - 画布增强
    └── ShopForm.vue             # 修改 - position参数
```
