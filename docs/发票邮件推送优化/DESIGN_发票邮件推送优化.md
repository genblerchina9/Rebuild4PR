# 发票邮件推送优化方案

> 版本: 1.0.0
> 日期: 2026-03-19
> 状态: 待确认

---

## 一、需求背景

当前诺诺开票和冲红业务已完成，但邮件推送功能存在以下问题：

1. **pushMode 逻辑错误**：邮箱交付方式未能正确触发诺诺邮件推送
2. **交付方式冗余**：后台PC端不需要微信卡包选项
3. **缺少补推功能**：已开票的发票无法重新发送邮件
4. **文件留存不完整**：仅保存 PDF，缺少 OFD 和 XML 格式

---

## 二、方案概述

| 序号 | 需求 | 方案 | 优先级 |
|-----|------|-----|-------|
| 1 | 后台PC端移除微信卡包选项 | 前端只保留邮箱交付方式 | P0 |
| 2 | 修复 pushMode 逻辑 | 邮箱→pushMode=0，其他→pushMode=-1 | P0 |
| 3 | 新增补推邮件功能 | QQ邮箱SMTP + EmailService + 前端按钮 | P1 |
| 4 | 补推邮件发链接 | 邮件内容包含 PDF/OFD/XML 下载链接 | P1 |
| 5 | 留存 PDF/OFD/XML | 数据库加字段 + 实体类 + 解析保存 | P1 |

---

## 三、详细方案

### 3.1 交付方式调整

#### 3.1.1 各端交付方式

| 端 | 微信卡包 | 邮箱 | 说明 |
|---|:---:|:---:|---|
| 小程序端 | ✅ 保留 | ✅ 保留 | 小程序自己对接微信卡包API |
| 后台PC端 | ❌ 移除 | ✅ 仅保留 | 简化操作，默认邮箱方式 |

#### 3.1.2 前端修改

**文件**: `frontend/src/views/payment/invoice/request.vue`

```diff
- <el-radio-group v-model="requestForm.deliverType">
-   <el-radio value="1">{{ t('merchant.invoice.deliverTypeWechat') }}</el-radio>
-   <el-radio value="2">{{ t('merchant.invoice.deliverTypeEmail') }}</el-radio>
- </el-radio-group>

+ <!-- 后台PC端固定为邮箱方式 -->
+ <el-radio-group v-model="requestForm.deliverType" disabled>
+   <el-radio value="2">{{ t('merchant.invoice.deliverTypeEmail') }}</el-radio>
+ </el-radio-group>
```

**初始化默认值**：
```js
// 后台PC端默认邮箱方式
requestForm.deliverType = '2'
```

---

### 3.2 pushMode 逻辑修复

#### 3.2.1 诺诺 pushMode 参数说明

| pushMode | 含义 | 费用 |
|----------|------|------|
| -1 | 不推送 | 免费 |
| 0 | 邮箱推送 | 免费 |
| 1 | 手机短信 | 需购买短信包 |
| 2 | 邮箱+短信 | 需购买短信包 |

#### 3.2.2 交付方式与 pushMode 映射

| deliverType | 含义 | pushMode | 诺诺行为 |
|-------------|------|----------|---------|
| "1" | 微信卡包 | "-1" | 不推送，由小程序自己对接微信卡包 |
| "2" | 邮箱 | "0" | 诺诺自动发送邮件（链接形式） |

#### 3.2.3 代码修改

**文件**: `backend/src/main/java/com/mallmanagesystem/invoice/nuonuo/NuonuoInvoiceServiceImpl.java`

```java
// ========== 推送方式 ==========
// pushMode: -1=不推送, 0=邮箱, 1=手机短信(需购买短信包), 2=邮箱+短信
String deliverType = command.getDeliverType();
if ("2".equals(deliverType)) {
    // 邮箱交付：诺诺自动发邮件（免费）
    order.put("pushMode", "0");
} else {
    // 微信卡包或其他：诺诺不推送，由小程序自己处理
    order.put("pushMode", "-1");
}
```

---

### 3.3 补推邮件功能

#### 3.3.1 技术方案

```
补推流程：
后台发票管理页面 → 点击"补推邮件" → 输入邮箱地址 →
后端 InvoiceRecordService.deliverInvoice() →
  ↓
  从数据库读取 pdfUrl/ofdUrl/xmlUrl →
  构造邮件内容（包含下载链接）→
  EmailService 发送邮件
```

#### 3.3.2 邮件内容（链接形式）

```html
【咔咔租赁】电子发票交付通知

尊敬的客户：

您好！您的电子发票已开具成功，请点击以下链接下载：

📄 PDF格式：http://your-domain.com/api/invoice/download/pdf/{recordId}
📋 OFD格式：http://your-domain.com/api/invoice/download/ofd/{recordId}
📑 XML格式：http://your-domain.com/api/invoice/download/xml/{recordId}

发票信息：
- 发票号码：{invoiceNo}
- 开票日期：{invoiceDate}
- 价税合计：¥{amount}

如有疑问请联系客服。

咔咔租赁
```

#### 3.3.3 QQ邮箱 SMTP 配置

**步骤1：开启QQ邮箱SMTP服务**

1. 登录 QQ邮箱网页版 (mail.qq.com)
2. 点击 **设置** → **账户**
3. 找到 **POP3/IMAP/SMTP/Exchange/CardDAV/CalDAV服务**
4. 开启 **SMTP服务**
5. 按提示发送短信验证
6. **记录生成的授权码**（16位，只显示一次）

**步骤2：application.yml 配置**

```yaml
# 邮件服务配置（QQ邮箱）
mail:
  enabled: true
  host: smtp.qq.com
  port: 587
  username: your_qq@qq.com        # 你的QQ邮箱
  password: xxxxxxxxxxxxxxxx      # 授权码（不是QQ密码）
  from: your_qq@qq.com            # 发件人地址
  from-name: 咔咔租赁             # 发件人名称
```

#### 3.3.4 后端新增文件

| 文件 | 说明 |
|-----|------|
| `EmailConfig.java` | 邮件配置类 |
| `EmailService.java` | 邮件发送服务 |
| `InvoiceDownloadController.java` | 发票文件下载接口 |

#### 3.3.5 前端修改

**文件**: `frontend/src/views/payment/invoice/manage.vue`

新增"补推邮件"按钮，点击弹出邮箱输入框，调用 `/invoice/deliver` 接口。

---

### 3.4 发票文件留存（PDF/OFD/XML）

#### 3.4.1 数据库表修改

**文件**: `database/sql/107_add_invoice_file_urls.sql`

```sql
-- 添加发票文件URL字段
ALTER TABLE bill_invoice_record
ADD COLUMN ofd_url VARCHAR(500) COMMENT 'OFD文件地址' AFTER pdf_url,
ADD COLUMN xml_url VARCHAR(500) COMMENT 'XML文件地址' AFTER ofd_url;
```

#### 3.4.2 实体类修改

**文件**: `backend/src/main/java/com/mallmanagesystem/entity/BillInvoiceRecord.java`

```java
@TableField("pdf_url")
private String pdfUrl;

@TableField("ofd_url")
private String ofdUrl;  // 新增

@TableField("xml_url")
private String xmlUrl;  // 新增
```

#### 3.4.3 InvoiceResult 修改

**文件**: `backend/src/main/java/com/mallmanagesystem/invoice/result/InvoiceResult.java`

```java
private String pdfUrl;
private String ofdUrl;   // 已有
private String xmlUrl;   // 新增
```

#### 3.4.4 诺诺响应解析

**文件**: `backend/src/main/java/com/mallmanagesystem/invoice/nuonuo/NuonuoInvoiceServiceImpl.java`

```java
// parseQueryResult() 方法中
invoiceResult.setPdfUrl(result.getString("pdfUrl"));
invoiceResult.setOfdUrl(result.getString("ofdUrl"));
invoiceResult.setXmlUrl(result.getString("xmlUrl"));  // 待确认诺诺是否返回此字段
```

> **注意**：XML URL 需要确认诺诺 API 是否返回 `xmlUrl` 字段。如不返回，可能需要：
> - 方案A：联系诺诺确认 XML 下载接口
> - 方案B：从 OFD 文件中提取 XML（OFD 是 ZIP 格式，内含 XML）

---

## 四、实施计划

### 4.1 任务拆分

| 任务编号 | 任务名称 | 工作量 | 依赖 |
|---------|---------|-------|------|
| T1 | 修复 pushMode 逻辑 | 0.5h | - |
| T2 | 后台PC端移除微信卡包选项 | 0.5h | - |
| T3 | 数据库添加 ofd_url、xml_url 字段 | 0.5h | - |
| T4 | 实体类和 InvoiceResult 添加字段 | 0.5h | T3 |
| T5 | 诺诺响应解析保存 OFD/XML | 1h | T4 |
| T6 | 新增 EmailConfig 配置类 | 0.5h | - |
| T7 | 新增 EmailService 邮件服务 | 1h | T6 |
| T8 | 修改补推接口调用 EmailService | 0.5h | T7 |
| T9 | 前端发票管理页面添加补推按钮 | 1h | T8 |
| T10 | 测试验证 | 1h | T1-T9 |

**预计总工作量**：7小时

### 4.2 执行顺序

```
Phase 1（基础修复）:
  T1 → T2 → T3 → T4 → T5

Phase 2（补推功能）:
  T6 → T7 → T8 → T9

Phase 3（验证）:
  T10
```

---

## 五、风险评估

| 风险 | 影响 | 缓解措施 |
|-----|------|---------|
| 诺诺不返回 XML URL | 无法留存 XML | 先实现 PDF/OFD，XML 后续补充 |
| QQ邮箱发送限制 | 大量补推可能被限流 | 使用企业邮箱或配置多邮箱轮换 |
| 邮件被识别为垃圾邮件 | 客户收不到 | 配置 SPF/DKIM，优化邮件内容 |

---

## 六、验收标准

### 6.1 功能验收

- [ ] 后台PC端开票申请只显示邮箱选项
- [ ] 邮箱方式开票后，诺诺自动发送邮件
- [ ] 数据库 bill_invoice_record 表包含 pdf_url、ofd_url、xml_url 字段
- [ ] 开票后 PDF/OFD URL 正确保存（XML 待确认）
- [ ] 发票管理页面有"补推邮件"按钮
- [ ] 补推邮件能正常发送，内容包含下载链接
- [ ] 点击链接能正常下载发票文件

### 6.2 技术验收

- [ ] 代码符合项目规范
- [ ] 无编译错误和警告
- [ ] 关键操作有日志记录

---

## 七、待办事项（需人工支持）

| 事项 | 说明 | 负责人 |
|-----|------|-------|
| QQ邮箱授权码 | 需要一个QQ邮箱并开启SMTP获取授权码 | 运维/管理员 |
| 诺诺 XML URL 确认 | 联系诺诺技术支持确认是否返回 XML 下载地址 | 开发 |
| 生产环境邮件配置 | 部署时配置实际的邮箱参数 | 运维 |

---

## 八、确认清单

请确认以下内容后回复"确认执行"：

- [ ] 后台PC端移除微信卡包选项，仅保留邮箱
- [ ] pushMode 逻辑：邮箱→0，其他→-1
- [ ] 使用 QQ邮箱 SMTP 发送补推邮件
- [ ] 补推邮件发送链接（不发附件）
- [ ] 留存 PDF/OFD/XML 三种格式（XML 待确认诺诺支持）

---

**文档版本**: v1.0.0
**创建时间**: 2026-03-19
**创建人**: Claude
