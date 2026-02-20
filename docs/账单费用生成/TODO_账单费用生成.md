# 账单费用生成功能 - 待办事项

> 创建日期: 2026-02-16

---

## 一、数据库迁移

### 1.1 执行SQL脚本

**文件位置**: `backend/src/main/resources/sql/31_billing_enhance.sql`

**执行命令**:
```bash
mysql -u root -p mall_management < backend/src/main/resources/sql/31_billing_enhance.sql
```

**脚本内容摘要**:
- `contract_monthly_fee` 表新增字段: `fee_source`, `fee_type`, `payment_plan_id`, `created_by`
- `contract_payment_plan` 表新增字段: `bill_no`, `contract_no`, `merchant_name`, `asset_name`, `fee_source`
- 新增账单管理菜单 (ID: 2120)
- 新增账单管理权限 (ID: 2121-2124)
- 新增费用录入权限 (ID: 2104-2106, 2115)
- 创建账单编号序列表 `bill_no_sequence`

---

## 二、权限配置

### 2.1 需要分配给角色的权限

在系统管理 → 角色管理中，为相关角色分配以下权限：

| 权限标识 | 权限名称 | 所属菜单 |
|----------|----------|----------|
| `merchant:monthlyFee:manual` | 费用录入 | 月度费用 |
| `merchant:monthlyFee:batch` | 批量录入 | 月度费用 |
| `merchant:monthlyFee:import` | 费用导入 | 月度费用 |
| `merchant:paymentPlan:manual` | 手动生成 | 应付计划 |
| `merchant:billing:list` | 账单查询 | 账单管理 |
| `merchant:billing:query` | 账单详情 | 账单管理 |
| `merchant:billing:pay` | 账单收款 | 账单管理 |
| `merchant:billing:export` | 账单导出 | 账单管理 |
| `merchant:billing:refresh` | 刷新逾期 | 账单管理 |

### 2.2 菜单路径配置

确认以下菜单路径在路由中已配置：
- 账单管理: `/merchant/billing`

---

## 三、配置检查

### 3.1 路由配置

检查 `frontend/src/router/index.js` 是否包含账单管理路由：

```javascript
{
  path: 'billing',
  name: 'MerchantBilling',
  component: () => import('@/views/merchant/billing/index.vue'),
  meta: { title: '账单管理', icon: 'receipt' }
}
```

### 3.2 EasyExcel依赖

确认后端 `pom.xml` 包含 EasyExcel 依赖：

```xml
<dependency>
    <groupId>com.alibaba</groupId>
    <artifactId>easyexcel</artifactId>
    <version>3.3.2</version>
</dependency>
```

---

## 四、功能测试清单

### 4.1 月度费用生成

1. 创建一个包含分段配置的合同
2. 点击"生成月度费用"按钮
3. 验证：
   - 面积参数是否正确传入（P1修复）
   - 累计递增是否按年度复合计算（P2修复）
   - 免租期是否正确标记
   - 出单日期根据配置类型计算

### 4.2 合同生效自动生成

1. 将合同状态改为"生效中"
2. 验证首期账单是否自动生成

### 4.3 费用录入

1. **单条录入**: 打开费用录入弹窗，填写费用信息，保存
2. **批量录入**: 选择多个合同，批量录入费用
3. **Excel导入**:
   - 下载模板
   - 填写数据
   - 上传校验
   - 确认导入

### 4.4 账单管理

1. 访问账单管理页面
2. 测试搜索筛选功能
3. 测试收款登记
4. 测试刷新逾期状态
5. 测试导出功能

---

## 五、已知问题修复

### 5.1 getCurrentUsername()

**位置**: `ContractMonthlyFeeServiceImpl.java:650`

**现状**: 返回硬编码 "system"

**建议**: 对接 Spring Security 获取当前登录用户

```java
private String getCurrentUsername() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth != null && auth.isAuthenticated()) {
        return auth.getName();
    }
    return "system";
}
```

### 5.2 导入缓存优化

**现状**: 使用内存缓存 `ConcurrentHashMap`

**建议**: 生产环境改用 Redis

---

## 六、前后端联调检查

### 6.1 API路径一致性

已修复:
- 前端 API BASE_URL: `/merchant/monthly-fee`
- 后端 Controller: `/merchant/monthly-fee`

### 6.2 字段映射

确认以下字段在前后端一致：
- `feeSource` (CONTRACT/MANUAL)
- `feeType` (NORMAL/ADJUST/REDUCE/SUPPLEMENT)
- `status` (PENDING/PAID/PARTIAL/OVERDUE)

---

*生成时间: 2026-02-16*
