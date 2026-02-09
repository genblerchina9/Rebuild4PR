# CONSENSUS - 组织与部门关系优化

## 决策结论
1. 组织仅保留 level 1(总部) + level 2(门店/项目)
2. 总部也有自己的部门结构
3. 仅修复绑定关系，不做数据迁移

## 改动清单

### 后端
| 改动 | 文件 | 说明 |
|------|------|------|
| dept tree 支持 orgId 过滤 | DeptController, IDeptService, DeptServiceImpl | `/dept/tree?orgId=X` 返回指定组织的部门树 |

### 前端
| 改动 | 文件 | 说明 |
|------|------|------|
| 新增 getOrgsForSelect API | organization.js | 同时加载 level 1+2 组织供选择 |
| 新增 getDeptTreeByOrg API | dept.js | 调用 `/dept/tree?orgId=X` |
| 修复部门表单组织绑定 | DeptForm.vue | 加载全部组织(1+2)，orgId必填 |
| 修复用户表单级联 | user/index.vue | 加载全部组织，orgId必填，部门按org过滤 |
| 部门列表增加组织筛选 | dept/index.vue | 工具栏加组织筛选器，表格显示所属组织列 |

### 验收标准
1. 部门管理中"所属组织"能选到总部和所有门店
2. 创建/编辑部门时 orgId 正确保存到数据库
3. 用户管理中选择组织后，部门下拉只显示该组织的部门
4. 部门列表可按组织筛选，表格中显示所属组织名称
