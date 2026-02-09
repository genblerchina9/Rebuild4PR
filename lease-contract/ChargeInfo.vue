<template>
  <div class="charge-info">
    <!-- 权益物分摊 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">权益物分摊</h3>
        <el-button v-if="isEditing" type="primary" @click="addEquityItem"
          >+ 添加权益物</el-button
        >
      </div>
      <div class="table-container">
        <el-table
          :data="equityData"
          border
          max-height="120"
          style="width: 100%"
        >
          <el-table-column prop="equityType" label="权益物类型" width="160">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.equityType"
                placeholder="权益物类型"
                style="width: 100%"
              >
                <el-option
                  v-for="item in benefitTypeList"
                  :key="item.ID"
                  :label="item.NAME"
                  :value="item.ID"
                />
                <el-option
                  v-if="benefitTypeList.length === 0"
                  label="无数据"
                  value=""
                  disabled
                />
              </el-select>
              <span v-else>{{ getBenefitTypeName(row.equityType) }}</span>
              <div
                v-if="isEditing"
                style="font-size: 10px; color: #999; margin-top: 2px"
              >
                权益物类型数量: {{ benefitTypeList.length }}
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="dealType" label="处理类型" width="160">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.dealType"
                placeholder="处理类型"
                style="width: 100%"
              >
                <el-option label="发券" value="0" />
                <el-option label="用券" value="1" />
              </el-select>
              <span v-else>{{ getDealTypeName(row.dealType) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="minDiscount" label="折扣下限" width="160">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.minDiscount"
                type="number"
                placeholder="折扣下限"
              />
              <span v-else>{{ row.minDiscount }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="maxDiscount" label="折扣上限" width="160">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.maxDiscount"
                type="number"
                placeholder="折扣上限"
              />
              <span v-else>{{ row.maxDiscount }}</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="shareRatio"
            label="商户承担比例(%)"
            min-width="120"
          >
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.shareRatio"
                type="number"
                placeholder="承担比例"
              />
              <span v-else>{{ row.shareRatio }}</span>
            </template>
          </el-table-column>
          <el-table-column
            v-if="isEditing"
            label="操作"
            width="80"
            fixed="right"
            align="center"
          >
            <template #default="{ $index }">
              <el-button type="danger" link @click="removeEquityItem($index)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 保证金 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">保证金</h3>
        <el-button v-if="isEditing" type="primary" @click="addDepositItem"
          >+ 添加保证金</el-button
        >
      </div>
      <div class="table-container">
        <el-table
          :data="depositData"
          border
          max-height="120"
          style="width: 100%"
        >
          <el-table-column prop="depositItem" label="保证金项目" width="160">
            <template #default="{ row, $index }">
              <el-button
                v-if="isEditing"
                type="primary"
                link
                style="width: 100%; text-align: left"
                @click="selectDepositItem(row, $index)"
              >
                {{ row.depositItemName || "选择保证金项目" }}
              </el-button>
              <span v-else>{{ row.depositItemName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeMethod" label="收费方式" width="160">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeMethod"
                placeholder="收费方式"
                style="width: 100%"
              >
                <el-option label="现金" value="0" />
                <el-option label="账扣" value="1" />
              </el-select>
              <span v-else>{{ getChargeMethodName(row.chargeMethod) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeAmount" label="收费金额" width="160">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.chargeAmount"
                type="number"
                placeholder="收费金额"
              />
              <span v-else>{{ row.chargeAmount }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="returnTime" label="退款时间" min-width="160">
            <template #default="{ row, $index }">
              <el-date-picker
                v-if="isEditing"
                v-model="row.returnTime"
                type="date"
                placeholder="退款时间"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
              <span v-else>{{ row.returnTime }}</span>
            </template>
          </el-table-column>
          <el-table-column
            v-if="isEditing"
            label="操作"
            width="80"
            fixed="right"
            align="center"
          >
            <template #default="{ $index }">
              <el-button type="danger" link @click="removeDepositItem($index)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 收费项目 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">收费项目</h3>
        <div style="display: flex; gap: 8px">
          <el-button v-if="isEditing" type="primary" @click="addChargeItem"
            >+ 添加收费项目</el-button
          >
          <el-button
            v-if="isEditing"
            type="success"
            @click="decomposeChargeItems"
            >分解收费项目</el-button
          >
        </div>
      </div>
      <div class="table-container" style="overflow-x: auto">
        <el-table
          :data="chargeItemData"
          border
          max-height="120"
          style="min-width: 1400px"
        >
          <el-table-column prop="chargeItem" label="收费项目" min-width="160">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.chargeItem"
                placeholder="收费项目"
              />
              <span v-else>{{ row.chargeItem }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="startDate" label="开始日期" width="160">
            <template #default="{ row, $index }">
              <el-date-picker
                v-if="isEditing"
                v-model="row.startDate"
                type="date"
                placeholder="开始日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
              <span v-else>{{ row.startDate }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="endDate" label="结束日期" width="160">
            <template #default="{ row, $index }">
              <el-date-picker
                v-if="isEditing"
                v-model="row.endDate"
                type="date"
                placeholder="结束日期"
                format="YYYY-MM-DD"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
              <span v-else>{{ row.endDate }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeMethod" label="收费方式" width="160">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeMethod"
                placeholder="收费方式"
                style="width: 100%"
              >
                <el-option label="现金" value="0" />
                <el-option label="账扣" value="1" />
              </el-select>
              <span v-else>{{ getChargeMethodName(row.chargeMethod) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeType" label="收费类型" width="160">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeType"
                placeholder="收费类型"
                style="width: 100%"
              >
                <el-option label="月固定扣款" value="0" />
                <el-option label="按天调整的月固定扣款" value="1" />
                <el-option label="每平米单价" value="2" />
                <el-option label="每平米每日单价" value="5" />
                <el-option label="按销售比例扣款" value="3" />
                <el-option label="按会员销售扣款" value="4" />
              </el-select>
              <span v-else>{{ getChargeTypeName(row.chargeType) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="unitPrice" label="单价" width="80">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.unitPrice"
                type="number"
                placeholder="单价"
              />
              <span v-else>{{ row.unitPrice }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeAmount" label="收费金额" width="100">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.chargeAmount"
                type="number"
                placeholder="收费金额"
              />
              <span v-else>{{ row.chargeAmount }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeRule" label="收费规则" width="100">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeRule"
                placeholder="收费规则"
                style="width: 100%"
              >
                <el-option label="月收" value="1" />
                <el-option label="季收" value="2" />
                <el-option label="年收" value="3" />
              </el-select>
              <span v-else>{{ getChargeRuleName(row.chargeRule) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="lateRule" label="滞纳规则" width="100">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.lateRule"
                placeholder="滞纳规则"
                style="width: 100%"
              >
                <el-option label="滞纳金千分之三" value="1" />
                <el-option label="滞纳金千分之五" value="2" />
              </el-select>
              <span v-else>{{ getLateRuleName(row.lateRule) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="deductionRate" label="扣率(%)" width="80">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.deductionRate"
                type="number"
                placeholder="扣率"
              />
              <span v-else>{{ row.deductionRate }}</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="deductionLimit"
            label="累计扣款限额"
            width="160"
          >
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.deductionLimit"
                type="number"
                placeholder="扣款限额"
              />
              <span v-else>{{ row.deductionLimit }}</span>
            </template>
          </el-table-column>
          <el-table-column label="预览分解" width="90" align="center">
            <template #default="{ row, $index }">
              <el-button
                type="primary"
                link
                :disabled="!isEditing"
                @click="previewDecomposition(row)"
              >
                预览
              </el-button>
            </template>
          </el-table-column>
          <el-table-column
            v-if="isEditing"
            label="操作"
            width="80"
            fixed="right"
            align="center"
          >
            <template #default="{ $index }">
              <el-button type="danger" link @click="removeChargeItem($index)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 支付方式收费项目 -->
    <div class="info-block">
      <div class="block-header">
        <h3 class="block-title">支付方式收费项目</h3>
        <el-button v-if="isEditing" type="primary" @click="addPaymentItem"
          >+ 添加支付方式</el-button
        >
      </div>
      <div class="table-container">
        <el-table
          :data="paymentData"
          border
          max-height="120"
          style="width: 100%"
        >
          <el-table-column
            prop="chargeAllocType"
            label="收费分摊类型"
            width="140"
          >
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeAllocType"
                placeholder="收费分摊类型"
                style="width: 100%"
              >
                <el-option
                  v-for="item in chargingAllocTypeList"
                  :key="item.ID"
                  :label="item.NAME"
                  :value="item.ID"
                />
              </el-select>
              <span v-else>{{
                getChargeAllocTypeName(row.chargeAllocType)
              }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeItem" label="收费项目" min-width="120">
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.chargeItem"
                placeholder="收费项目"
              />
              <span v-else>{{ row.chargeItem }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="chargeMethod" label="收费方式" width="110">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.chargeMethod"
                placeholder="收费方式"
                style="width: 100%"
              >
                <el-option label="现金" value="0" />
                <el-option label="账扣" value="1" />
              </el-select>
              <span v-else>{{ getChargeMethodName(row.chargeMethod) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="lateRule" label="滞纳规则" width="110">
            <template #default="{ row, $index }">
              <el-select
                v-if="isEditing"
                v-model="row.lateRule"
                placeholder="滞纳规则"
                style="width: 100%"
              >
                <el-option label="滞纳金千分之三" value="1" />
                <el-option label="滞纳金千分之五" value="2" />
              </el-select>
              <span v-else>{{ getLateRuleName(row.lateRule) }}</span>
            </template>
          </el-table-column>
          <el-table-column
            prop="apportionPct"
            label="扣款比例(%)"
            min-width="120"
          >
            <template #default="{ row, $index }">
              <el-input
                v-if="isEditing"
                v-model="row.apportionPct"
                type="number"
                placeholder="扣款比例"
              />
              <span v-else>{{ row.apportionPct }}</span>
            </template>
          </el-table-column>
          <el-table-column
            v-if="isEditing"
            label="操作"
            width="80"
            fixed="right"
            align="center"
          >
            <template #default="{ $index }">
              <el-button type="danger" link @click="removePaymentItem($index)"
                >删除</el-button
              >
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <!-- 保证金项目选择对话框 -->
    <el-dialog
      v-model="depositDialogVisible"
      title="选择保证金项目"
      width="600px"
    >
      <el-table
        :data="depositItemList"
        highlight-current-row
        style="cursor: pointer"
        @row-click="selectDepositItemFromDialog"
      >
        <el-table-column prop="NAME" label="保证金项目名称" />
        <el-table-column prop="ID" label="项目编号" width="100" />
      </el-table>

      <div
        v-if="depositItemList.length === 0"
        style="text-align: center; padding: 20px; color: #999"
      >
        暂无保证金项目数据
      </div>

      <template #footer>
        <el-button @click="depositDialogVisible = false">取消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { leaseContractApi } from "./api";

const props = defineProps({
  equityData: {
    type: Array,
    default: () => []
  },
  depositData: {
    type: Array,
    default: () => []
  },
  chargeItemData: {
    type: Array,
    default: () => []
  },
  paymentData: {
    type: Array,
    default: () => []
  },
  isEditing: {
    type: Boolean,
    default: false
  }
});

const emit = defineEmits([
  "add-equity-item",
  "remove-equity-item",
  "add-deposit-item",
  "remove-deposit-item",
  "add-charge-item",
  "remove-charge-item",
  "add-payment-item",
  "remove-payment-item",
  "decompose-charge-items",
  "preview-decomposition"
]);

// 数据源
const benefitTypeList = ref([]);
const depositItemList = ref([]);
const chargingAllocTypeList = ref([]);

// 对话框状态
const depositDialogVisible = ref(false);
const currentDepositRow = ref(null);
const currentDepositIndex = ref(-1);

// 加载数据
const loadBenefitTypes = async () => {
  try {
    console.log("🔄 开始加载权益物类型数据...");
    const response = await leaseContractApi.getBenefitTypes();
    console.log("权益物类型API响应:", response);
    if (response.code === 200) {
      benefitTypeList.value = response.data;
      console.log("✅ 权益物类型数据加载成功，数量:", response.data.length);
    } else {
      console.warn("⚠️ 权益物类型API返回错误:", response.message);
    }
  } catch (error) {
    console.error("❌ 加载权益物类型失败:", error);
  }
};

const loadDepositItems = async () => {
  try {
    console.log("🔄 开始加载保证金项目数据...");
    const response = await leaseContractApi.getDepositItems();
    console.log("保证金项目API响应:", response);
    if (response.code === 200) {
      depositItemList.value = response.data;
      console.log("✅ 保证金项目数据加载成功，数量:", response.data.length);
    } else {
      console.warn("⚠️ 保证金项目API返回错误:", response.message);
    }
  } catch (error) {
    console.error("❌ 加载保证金项目失败:", error);
  }
};

const loadChargingAllocTypes = async () => {
  try {
    console.log("🔄 开始加载收费分摊类型数据...");
    const response = await leaseContractApi.getChargingAllocTypes();
    console.log("收费分摊类型API响应:", response);
    if (response.code === 200) {
      chargingAllocTypeList.value = response.data;
      console.log("✅ 收费分摊类型数据加载成功，数量:", response.data.length);
    } else {
      console.warn("⚠️ 收费分摊类型API返回错误:", response.message);
    }
  } catch (error) {
    console.error("❌ 加载收费分摊类型失败:", error);
  }
};

// 初始化
onMounted(() => {
  loadBenefitTypes();
  loadDepositItems();
  loadChargingAllocTypes();
});

// 权益物分摊操作
const addEquityItem = () => {
  emit("add-equity-item");
};

const removeEquityItem = index => {
  emit("remove-equity-item", index);
};

// 保证金操作
const addDepositItem = () => {
  emit("add-deposit-item");
};

const removeDepositItem = index => {
  emit("remove-deposit-item", index);
};

const selectDepositItem = (row, index) => {
  currentDepositRow.value = row;
  currentDepositIndex.value = index;
  depositDialogVisible.value = true;
};

const selectDepositItemFromDialog = row => {
  if (currentDepositRow.value) {
    currentDepositRow.value.depositItem = row.ID;
    currentDepositRow.value.depositItemName = row.NAME;
  }
  depositDialogVisible.value = false;
};

// 收费项目操作
const addChargeItem = () => {
  emit("add-charge-item");
};

const removeChargeItem = index => {
  emit("remove-charge-item", index);
};

const decomposeChargeItems = () => {
  emit("decompose-charge-items");
};

const previewDecomposition = row => {
  emit("preview-decomposition", row);
};

// 支付方式操作
const addPaymentItem = () => {
  emit("add-payment-item");
};

const removePaymentItem = index => {
  emit("remove-payment-item", index);
};

// 辅助函数
const getBenefitTypeName = typeId => {
  const type = benefitTypeList.value.find(item => item.ID === typeId);
  return type ? type.NAME : "未知";
};

const getDealTypeName = type => {
  const typeMap = {
    0: "发券",
    1: "用券"
  };
  return typeMap[type] || "未知";
};

const getChargeMethodName = method => {
  const methodMap = {
    0: "现金",
    1: "账扣"
  };
  return methodMap[method] || "未知";
};

const getChargeTypeName = type => {
  const typeMap = {
    0: "月固定扣款",
    1: "按天调整的月固定扣款",
    2: "每平米单价",
    3: "按销售比例扣款",
    4: "按会员销售扣款",
    5: "每平米每日单价"
  };
  return typeMap[type] || "未知";
};

const getChargeRuleName = rule => {
  const ruleMap = {
    1: "月收",
    2: "季收",
    3: "年收"
  };
  return ruleMap[rule] || "未知";
};

const getLateRuleName = rule => {
  const ruleMap = {
    1: "滞纳金千分之三",
    2: "滞纳金千分之五"
  };
  return ruleMap[rule] || "未知";
};

const getChargeAllocTypeName = typeId => {
  const type = chargingAllocTypeList.value.find(item => item.ID === typeId);
  return type ? type.NAME : "未知";
};
</script>

<style lang="scss" scoped>

.charge-info {
  padding: 8px;
}

.info-block {
  border: 1px solid #e0e0e0;
  border-radius: 4px;
  padding: 8px;
  margin-bottom: 8px;

  .block-title {
    margin: 0 0 6px 0;
    font-size: 13px;
    font-weight: 600;
    color: #333;
    border-bottom: 1px solid #f0f0f0;
    padding-bottom: 4px;
  }

  .block-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 8px;
  }
}

.table-container {
  :deep(.el-table) {
    font-size: 14px;

    .el-table__header {
      th {
        background: #f8f9fa;
        font-size: 14px;
        font-weight: 500;
        color: #666;
        padding: 4px 8px;
      }
    }

    .el-table__body {
      td {
        padding: 4px 8px;
      }
    }
  }
}

// 统一组件尺寸 - 强制覆盖Element Plus样式
:deep(.el-input) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-select) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-date-picker) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-button) {
  font-size: 14px !important;
  padding: 4px 8px !important;
  height: 32px !important;
}

// 表格内强制样式
:deep(.el-table .el-input) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-table .el-select) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-table .el-date-picker) {
  .el-input__wrapper {
    min-height: 32px !important;
    max-height: 32px !important;
  }

  .el-input__inner {
    font-size: 14px !important;
    height: 30px !important;
    line-height: 30px !important;
  }
}

:deep(.el-table .el-button) {
  font-size: 14px !important;
  padding: 4px 8px !important;
  height: 32px !important;
}
</style>
