# ACCEPTANCE - 组织与部门关系优化

## 完成情况

### 后端改动
| 文件 | 改动 | 状态 |
|------|------|------|
| `IDeptService.java` | 新增 `listDeptTreeByOrgId(Long orgId)` 接口方法 | Done |
| `DeptServiceImpl.java` | 实现 `listDeptTreeByOrgId`，按 orgId 查询并构建部门树 | Done |
| `DeptController.java` | `/dept/tree` 接口新增可选 `orgId` 参数 | Done |

### 前端改动
| 文件 | 改动 | 状态 |
|------|------|------|
| `organization.js` | 新增 `getOrgsForSelect()` 函数，同时加载 level 1+2 组织 | Done |
| `dept.js` | `getDeptTree()` 支持可选 `orgId` 参数 | Done |
| `system/dept.js` | `getDeptTree()` 支持可选 `orgId` 参数 | Done |
| `DeptForm.vue` | 组织选择器加载总部+门店；orgId 改为必填；显示组织级别标签 | Done |
| `user/index.vue` | 组织选择器加载总部+门店；orgId 必填；选组织后从后端加载该组织的部门树 | Done |
| `dept/index.vue` | 工具栏新增组织筛选下拉框；表格新增"所属组织"列 | Done |

### 编译验证
- Maven 编译: BUILD SUCCESS
- 后端启动: 端口 8092 正常
- 前端热更新: Vite HMR 正常

## 接下来需要手动操作

由于选择了"仅修复绑定关系"方案，**现有的部门数据 orgId 仍为 NULL**，需要通过界面手动操作：

1. **进入部门管理** → 编辑每个部门 → 选择"所属组织" → 保存
2. 把现有的 5 个部门（招商部、运营部、财务部、工程部等）绑定到总部
3. 为各门店创建新的部门并绑定
4. **进入用户管理** → 编辑用户 → 选择"所属组织" → 选择"部门" → 保存
