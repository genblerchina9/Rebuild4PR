# 联营合同工作流审批 + 商品自动建档 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 联营合同接入独立工作流审批，审批通过时按扣率设置自动批量创建商品。

**Architecture:** 新建 `JointContractWorkflowCallback`（businessType=`JOINT_CONTRACT`），在 `onApproved` 回调中调用 `MerchantProductServiceImpl.generateProductsForJoint()` 批量创建商品。修改 `JointContractServiceImpl.submitForApproval()` 接入工作流引擎，保留降级逻辑。

**Tech Stack:** Spring Boot + MyBatis-Plus + Workflow Engine + Java 8

---

## Task 1: 新增 `IMerchantProductService.generateProductsForJoint()` 接口方法

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/IMerchantProductService.java`

- [ ] **Step 1: 在接口中添加新方法声明**

在 `IMerchantProductService.java` 末尾（`batchSaveWithBinding` 方法之后）添加：

```java
import com.mallmanagesystem.joint.entity.JointContract;

/**
 * 联营合同审批通过时，自动按扣率设置批量建档商品
 *
 * 规则：
 * 1. 默认商品：按合同 defaultCommissionRate 创建
 * 2. 扣率商品：按 JointCommissionRate 的 rateGroup 去重，每组创建一个商品
 * 3. 所有商品 productType = "JOINT"
 */
List<MerchantProduct> generateProductsForJoint(JointContract contract);
```

- [ ] **Step 2: 验证编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: 编译失败（接口方法未实现），确认方法签名正确

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/IMerchantProductService.java
git commit -m "feat: add generateProductsForJoint() interface method"
```

---

## Task 2: 实现 `MerchantProductServiceImpl.generateProductsForJoint()`

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/service/impl/MerchantProductServiceImpl.java`

- [ ] **Step 1: 添加依赖注入**

在 `MerchantProductServiceImpl` 的成员变量区（第42行 `contractPeriodCommissionMapper` 之后）添加：

```java
private final JointCommissionRateMapper jointCommissionRateMapper;
```

并在文件顶部添加 import：

```java
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.entity.JointCommissionRate;
import com.mallmanagesystem.joint.mapper.JointCommissionRateMapper;
```

- [ ] **Step 2: 实现 `generateProductsForJoint()` 方法**

在 `MerchantProductServiceImpl` 类末尾（`batchSaveWithBinding` 方法之后）添加：

```java
@Override
@Transactional
public List<MerchantProduct> generateProductsForJoint(JointContract contract) {
    List<MerchantProduct> created = new ArrayList<MerchantProduct>();

    if (contract == null || contract.getId() == null) {
        log.warn("联营合同为空，跳过商品建档");
        return created;
    }

    // 幂等检查：通过绑定表查是否已有该合同的绑定记录
    List<MerchantProductContract> existingBindings = productContractMapper.selectByContractId(contract.getId());
    if (existingBindings != null && !existingBindings.isEmpty()) {
        log.info("联营合同已有商品绑定，跳过建档, contractId={}, count={}",
                contract.getId(), existingBindings.size());
        for (MerchantProductContract binding : existingBindings) {
            MerchantProduct product = getById(binding.getProductId());
            if (product != null) {
                created.add(product);
            }
        }
        return created;
    }

    String username;
    try {
        username = SecurityUtils.getCurrentUsername();
    } catch (Exception e) {
        username = "system";
    }

    // 1. 创建默认商品（按合同 defaultCommissionRate）
    MerchantProduct defaultProduct = createJointProduct(
            contract.getMerchantName() + " - 默认商品",
            contract.getMainBrandId(),
            contract.getDefaultCommissionRate(),
            contract.getId(),
            contract.getMerchantId(),
            1, // isDefault
            username
    );
    created.add(defaultProduct);

    // 2. 按 rateGroup 去重，每组创建一个扣率商品
    List<JointCommissionRate> rates = jointCommissionRateMapper.selectList(
            new LambdaQueryWrapper<JointCommissionRate>()
                    .eq(JointCommissionRate::getContractId, contract.getId())
                    .orderByAsc(JointCommissionRate::getRateGroup)
                    .orderByAsc(JointCommissionRate::getTierIndex)
    );

    // 按 rateGroup 分组，取每组的第一个（tierIndex 最小）
    Map<Integer, JointCommissionRate> firstRateByGroup = new java.util.LinkedHashMap<Integer, JointCommissionRate>();
    if (rates != null) {
        for (JointCommissionRate rate : rates) {
            if (!firstRateByGroup.containsKey(rate.getRateGroup())) {
                firstRateByGroup.put(rate.getRateGroup(), rate);
            }
        }
    }

    for (Map.Entry<Integer, JointCommissionRate> entry : firstRateByGroup.entrySet()) {
        JointCommissionRate rate = entry.getValue();
        MerchantProduct rateProduct = createJointProduct(
                contract.getMerchantName() + " - " + rate.getRateName(),
                contract.getMainBrandId(),
                rate.getCommissionRate(),
                contract.getId(),
                contract.getMerchantId(),
                0, // isDefault
                username
        );
        created.add(rateProduct);
    }

    log.info("联营合同商品自动建档完成, contractId={}, count={}", contract.getId(), created.size());
    return created;
}

/**
 * 创建单个联营商品 + 绑定记录
 */
private MerchantProduct createJointProduct(String productName, Long brandId,
                                            BigDecimal commissionRate, Long contractId,
                                            Long merchantId, int isDefault, String username) {
    // 创建商品主数据
    String productCode = generateProductCode();
    MerchantProduct product = new MerchantProduct();
    product.setProductCode(productCode);
    product.setProductName(productName);
    product.setBrandId(brandId);
    product.setProductType("JOINT");
    product.setUnit("件");
    product.setStatus(1);
    // 兼容过渡字段
    product.setMerchantId(merchantId);
    product.setContractId(contractId);
    product.setCommissionRate(commissionRate);
    product.setIsDefault(isDefault);
    product.setCreateBy(username);
    save(product);

    // 创建绑定记录
    MerchantProductContract binding = new MerchantProductContract();
    binding.setProductId(product.getId());
    binding.setContractId(contractId);
    binding.setMerchantId(merchantId);
    binding.setCommissionRate(commissionRate != null ? commissionRate : BigDecimal.ZERO);
    binding.setSettlementMethod("COMMISSION");
    binding.setIsDefault(isDefault);
    binding.setStatus(1);
    binding.setSortOrder(0);
    binding.setCreateBy(username);
    productContractMapper.insert(binding);

    log.info("联营商品创建成功, productCode={}, commissionRate={}, isDefault={}",
            productCode, commissionRate, isDefault);
    return product;
}
```

- [ ] **Step 3: 验证编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: 编译通过

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/service/impl/MerchantProductServiceImpl.java
git commit -m "feat: implement generateProductsForJoint() for joint contract product creation"
```

---

## Task 3: 新建 `JointContractWorkflowCallback`

**Files:**
- Create: `backend/src/main/java/com/mallmanagesystem/workflow/handler/JointContractWorkflowCallback.java`

- [ ] **Step 1: 创建回调类**

创建文件 `backend/src/main/java/com/mallmanagesystem/workflow/handler/JointContractWorkflowCallback.java`：

```java
package com.mallmanagesystem.workflow.handler;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.mallmanagesystem.joint.entity.JointContract;
import com.mallmanagesystem.joint.service.IJointContractService;
import com.mallmanagesystem.service.IMerchantProductService;
import com.mallmanagesystem.entity.MerchantProduct;
import com.mallmanagesystem.workflow.entity.WfProcessInstance;
import com.mallmanagesystem.workflow.mapper.WfProcessInstanceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 联营合同审批工作流回调
 *
 * <p>联营合同独立工作流回调，businessType = "JOINT_CONTRACT"，
 * 与租赁合同的 ContractWorkflowCallback 完全解耦。</p>
 *
 * <p>审批通过时自动创建商品（按扣率设置批量建档）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JointContractWorkflowCallback implements WorkflowBusinessCallback {

    private final IJointContractService jointContractService;
    private final IMerchantProductService merchantProductService;
    private final WfProcessInstanceMapper processInstanceMapper;

    @Override
    public String getBusinessType() {
        return "JOINT_CONTRACT";
    }

    /**
     * 流程启动回调 - 将合同设为待审批状态
     */
    @Override
    public void onProcessStart(Long businessId, Long processInstanceId) {
        log.info("【联营合同流程启动】contractId={}, processInstanceId={}", businessId, processInstanceId);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }
        contract.setStatus("PENDING");
        contract.setWorkflowInstanceId(String.valueOf(processInstanceId));
        jointContractService.updateById(contract);
    }

    /**
     * 审批通过回调 - 合同生效 + 自动建档商品
     *
     * <p>仅新签合同触发商品建档（续签/变更不重复建档）。</p>
     */
    @Override
    public void onApproved(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【联营合同审批通过】contractId={}, comment={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        // 更新合同状态为生效
        contract.setStatus("EFFECTIVE");
        jointContractService.updateById(contract);

        // 仅新签合同：自动建档商品
        boolean isNew = contract.getContractType() == null || "NEW".equals(contract.getContractType());
        if (isNew) {
            try {
                List<MerchantProduct> products = merchantProductService.generateProductsForJoint(contract);
                log.info("联营合同审批通过，商品自动建档成功, contractId={}, productCount={}",
                        businessId, products != null ? products.size() : 0);
            } catch (Exception e) {
                log.error("联营合同商品自动建档失败, contractId={}, error={}", businessId, e.getMessage(), e);
            }
        }
    }

    /**
     * 审批驳回回调 - 合同退回草稿
     */
    @Override
    public void onRejected(Long businessId, String comment, Map<String, Object> variables) {
        log.info("【联营合同审批驳回】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }
        contract.setStatus("DRAFT");
        contract.setWorkflowInstanceId(null);
        jointContractService.updateById(contract);
    }

    /**
     * 流程撤回回调 - 恢复为草稿
     */
    @Override
    public void onProcessWithdraw(Long businessId, String comment) {
        log.info("【联营合同流程撤回】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<JointContract> wrapper = new LambdaUpdateWrapper<JointContract>();
        wrapper.eq(JointContract::getId, businessId)
                .set(JointContract::getStatus, "DRAFT")
                .set(JointContract::getWorkflowInstanceId, null);
        jointContractService.update(wrapper);
    }

    /**
     * 流程终止回调 - 恢复为草稿
     */
    @Override
    public void onProcessTerminate(Long businessId, String comment) {
        log.info("【联营合同流程终止】contractId={}, reason={}", businessId, comment);
        JointContract contract = jointContractService.getById(businessId);
        if (contract == null) {
            log.warn("联营合同不存在, contractId={}", businessId);
            return;
        }

        LambdaUpdateWrapper<JointContract> wrapper = new LambdaUpdateWrapper<JointContract>();
        wrapper.eq(JointContract::getId, businessId)
                .set(JointContract::getStatus, "DRAFT")
                .set(JointContract::getWorkflowInstanceId, null);
        jointContractService.update(wrapper);
    }

    @Override
    public void onTaskCreated(Long businessId, String nodeName, Long assigneeId, String assigneeName) {
        log.info("【联营合同待办任务】contractId={}, nodeName={}, assignee={}({})",
                businessId, nodeName, assigneeName, assigneeId);
    }

    @Override
    public String getBusinessTitle(Long businessId) {
        JointContract contract = jointContractService.getById(businessId);
        if (contract != null) {
            return "联营合同审批-" + contract.getContractNo();
        }
        return "联营合同审批-" + businessId;
    }

    @Override
    public String getBusinessUrl(Long businessId) {
        return "/joint/contract?id=" + businessId;
    }
}
```

- [ ] **Step 2: 验证编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: 编译通过

- [ ] **Step 3: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/workflow/handler/JointContractWorkflowCallback.java
git commit -m "feat: add JointContractWorkflowCallback for joint contract approval workflow"
```

---

## Task 4: 修改 `JointContractServiceImpl.submitForApproval()` 接入工作流

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/service/impl/JointContractServiceImpl.java`

- [ ] **Step 1: 添加工作流服务依赖注入**

在 `JointContractServiceImpl` 类中，成员变量区（第52行 `brandMapper` 之后）添加：

```java
@Autowired(required = false)
private IWorkflowService workflowService;
```

并在类顶部添加 import：

```java
import com.mallmanagesystem.workflow.service.IWorkflowService;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.HashMap;
import java.util.Map;
```

由于类使用 `@RequiredArgsConstructor`，`@Autowired` 字段不通过构造器注入，所以直接加 `@Autowired(required = false)` 即可。

- [ ] **Step 2: 重写 `submitForApproval()` 方法**

将 `JointContractServiceImpl.java` 第216-228行的 `submitForApproval` 方法替换为：

```java
@Override
public void submitForApproval(Long id) {
    JointContract contract = this.getById(id);
    if (contract == null) {
        throw new RuntimeException("合同不存在");
    }
    if (!"DRAFT".equals(contract.getStatus())) {
        throw new RuntimeException("只有草稿状态的合同可以提交审批");
    }

    if (workflowService != null) {
        // 工作流模式：启动审批流程
        Map<String, Object> variables = new HashMap<String, Object>();
        variables.put("contractNo", contract.getContractNo());

        try {
            Long instanceId = workflowService.startProcess(
                    null, "JOINT_CONTRACT", id,
                    "联营合同审批-" + contract.getContractNo(), variables, contract.getMerchantId());
            log.info("联营合同审批流程已启动, contractId={}, contractNo={}, processInstanceId={}",
                    id, contract.getContractNo(), instanceId);
        } catch (Exception e) {
            log.warn("工作流启动失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
            // 降级：直接变更状态
            contract.setStatus("PENDING");
            contract.setUpdateTime(LocalDateTime.now());
            this.updateById(contract);
        }
    } else {
        // 降级模式：直接将合同状态改为 PENDING
        log.info("工作流服务不可用，使用降级模式");
        contract.setStatus("PENDING");
        contract.setUpdateTime(LocalDateTime.now());
        this.updateById(contract);
    }

    log.info("联营合同审批已提交, contractId={}, contractNo={}", id, contract.getContractNo());
}
```

- [ ] **Step 3: 添加 `JointContractServiceImpl` 的 `onProcessStart` 回调兼容**

确认 `submitForApproval` 中不再直接修改状态为 PENDING（工作流模式下由 `JointContractWorkflowCallback.onProcessStart` 处理）。检查上面的代码：工作流分支中，只有 catch 降级分支和 else 分支才直接修改状态，这是正确的。

- [ ] **Step 4: 验证编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: 编译通过

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/joint/service/impl/JointContractServiceImpl.java
git commit -m "feat: integrate workflow engine into joint contract submitForApproval"
```

---

## Task 5: 添加撤回接口

**Files:**
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/controller/JointContractController.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/service/IJointContractService.java`
- Modify: `backend/src/main/java/com/mallmanagesystem/joint/service/impl/JointContractServiceImpl.java`

- [ ] **Step 1: 在 `IJointContractService` 接口添加 `withdrawApproval` 方法**

在 `IJointContractService.java` 的 `submitForApproval` 方法声明之后添加：

```java
/**
 * 撤回审批
 */
void withdrawApproval(Long id);
```

- [ ] **Step 2: 在 `JointContractServiceImpl` 实现 `withdrawApproval`**

在 `JointContractServiceImpl` 的 `submitForApproval` 方法之后添加：

```java
@Override
public void withdrawApproval(Long id) {
    JointContract contract = this.getById(id);
    if (contract == null) {
        throw new RuntimeException("合同不存在");
    }
    if (!"PENDING".equals(contract.getStatus())) {
        throw new RuntimeException("只有审批中的合同可以撤回");
    }

    if (workflowService != null && contract.getWorkflowInstanceId() != null) {
        try {
            workflowService.withdrawProcess(Long.valueOf(contract.getWorkflowInstanceId()), "申请人撤回");
            log.info("联营合同审批已撤回, contractId={}", id);
            return;
        } catch (Exception e) {
            log.warn("工作流撤回失败，降级为直接状态变更, contractId={}, error={}", id, e.getMessage());
        }
    }

    // 降级模式：直接恢复为草稿
    contract.setStatus("DRAFT");
    contract.setWorkflowInstanceId(null);
    contract.setUpdateTime(LocalDateTime.now());
    this.updateById(contract);
}
```

- [ ] **Step 3: 在 `JointContractController` 添加撤回接口**

在 `JointContractController.java` 的 `submit` 方法（第69行）之后添加：

```java
@PostMapping("/{id}/withdraw")
@PreAuthorize("hasAuthority('joint:contract:submit')")
@Log(module = "联营合同", function = "撤回审批", description = "撤回联营合同审批")
public Result<Void> withdraw(@PathVariable Long id) {
    jointContractService.withdrawApproval(id);
    return Result.success();
}
```

- [ ] **Step 4: 验证编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: 编译通过

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/mallmanagesystem/joint/controller/JointContractController.java \
        backend/src/main/java/com/mallmanagesystem/joint/service/IJointContractService.java \
        backend/src/main/java/com/mallmanagesystem/joint/service/impl/JointContractServiceImpl.java
git commit -m "feat: add withdrawApproval for joint contract workflow"
```

---

## Task 6: 数据库配置 — 新增联营合同工作流业务类型

**Files:**
- Create SQL or execute via mysql-query

- [ ] **Step 1: 在 `wf_business_process` 表新增联营合同审批配置**

使用 mysql-query skill 执行：

```sql
INSERT INTO wf_business_process (business_type, business_type_name, auto_start, callback_class, status)
VALUES ('JOINT_CONTRACT', '联营合同审批', 0, 'jointContractWorkflowCallback', 1);
```

- [ ] **Step 2: 验证配置**

```sql
SELECT * FROM wf_business_process WHERE business_type = 'JOINT_CONTRACT';
```
Expected: 返回1行记录

- [ ] **Step 3: 确认流程定义存在**

检查是否有可用于联营合同的流程定义。如无，需在管理后台配置工作流节点（或复制租赁合同的流程定义）：

```sql
-- 查看现有流程定义
SELECT id, process_key, process_name, status FROM wf_process_definition WHERE status = 1 ORDER BY id DESC LIMIT 5;
```

在管理后台的工作流配置页面中，为 `JOINT_CONTRACT` 业务类型绑定一个流程定义（可复制租赁合同的节点配置）。

---

## Task 7: 前端 — 联营合同列表接入审批操作

**Files:**
- Modify: `frontend/src/views/joint/contract/index.vue`
- Modify: `frontend/src/views/joint/contract/components/DataTable.vue`

- [ ] **Step 1: 检查前端 `index.vue` 中 `handleWithdraw` 方法**

确认 `handleWithdraw` 方法存在且调用 `withdrawContract(id)` API。当前代码（约第407行）的 `handleSubmitApproval` 已存在。检查是否有 `handleWithdraw`。

查看 `index.vue` 中是否已有 `handleWithdraw` 方法。如果有，确认它调用了正确的 API。如果没有，添加：

```js
const handleWithdraw = async (row) => {
  const id = row?.id || formData.value.id
  if (!id) return
  try {
    await ElMessageBox.confirm(t('joint.contract.withdrawConfirm') || '确认撤回该审批？', '撤回审批', { type: 'warning' })
    await withdrawContract(id)
    ElMessage.success(t('joint.contract.withdrawSuccess') || '撤回成功')
    if (showForm.value) {
      formData.value.status = 'DRAFT'
      originalFormData.value = JSON.parse(JSON.stringify(formData.value))
      isEditing.value = false
    }
    getList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || t('common.operationFailed'))
  }
}
```

- [ ] **Step 2: 检查 `DataTable.vue` 中撤回按钮条件**

在 `DataTable.vue` 的操作列中，确认撤回按钮在 `status === 'PENDING'` 时显示。查看现有的操作列按钮条件渲染，确保 `withdraw` 事件正确绑定。

- [ ] **Step 3: 验证前端编译**

Run: `cd D:/Rebuild4PR/frontend && npx vite build --mode development 2>&1 | tail -5`
Expected: 构建成功

- [ ] **Step 4: Commit**

```bash
git add frontend/src/views/joint/contract/
git commit -m "feat: connect joint contract frontend to workflow approval actions"
```

---

## Task 8: 集成编译验证

**Files:** All modified files

- [ ] **Step 1: 后端全量编译**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && mvn compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 2: 前端全量编译**

Run: `cd D:/Rebuild4PR/frontend && npx vite build --mode development 2>&1 | tail -5`
Expected: 构建成功

- [ ] **Step 3: 启动后端验证服务正常**

Run: `cd D:/Rebuild4PR/backend && export JAVA_HOME="/d/java/jdk1.8.0_251" && export PATH="$JAVA_HOME/bin:/d/apache-maven-3.9.11/bin:$PATH" && nohup mvn spring-boot:run -q > logs/startup.log 2>&1 &`

等待15秒后验证：
```bash
curl -s http://localhost:9092/api/joint-contract/page?pageNum=1&pageSize=1 -H "Authorization: Bearer <token>" | head -20
```
Expected: 返回正常 JSON 响应

- [ ] **Step 4: Final commit（如有遗漏修复）**

```bash
git add -A
git commit -m "fix: resolve compilation issues for joint contract workflow integration"
```
