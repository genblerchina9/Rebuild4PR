<template>
  <div class="search-form-container">
    <el-form
      ref="formRef"
      :inline="true"
      :model="searchCondition"
      class="search-form bg-bg_color w-full pl-8 pt-[12px] overflow-auto"
    >
      <!-- 基础搜索条件 -->
      <el-form-item label="合同号" prop="CONT_NO">
        <el-input
          :model-value="searchCondition.CONT_NO"
          placeholder="请输入合同号"
          clearable
          class="w-[170px]!"
          @update:model-value="updateField('CONT_NO', $event)"
        />
      </el-form-item>

      <el-form-item label="商户" prop="SUPPLIER_NAME">
        <el-input
          :model-value="searchCondition.SUPPLIER_NAME"
          placeholder="请输入商户名称"
          clearable
          class="w-[200px]!"
          @update:model-value="updateField('SUPPLIER_NAME', $event)"
        />
      </el-form-item>

      <el-form-item label="项目" prop="CHANNEL_ID">
        <el-select
          :model-value="searchCondition.CHANNEL_ID"
          placeholder="请选择项目"
          clearable
          class="w-[150px]!"
          @update:model-value="updateField('CHANNEL_ID', $event)"
        >
          <el-option
            v-for="item in projectList"
            :key="item.ID"
            :label="item.NAME"
            :value="item.ID"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="签订部门" prop="OU_ID_PUR">
        <el-select
          :model-value="searchCondition.OU_ID_PUR"
          placeholder="请选择签订部门"
          clearable
          class="w-[150px]!"
          @update:model-value="updateField('OU_ID_PUR', $event)"
        >
          <el-option
            v-for="item in deptList"
            :key="item.ID"
            :label="item.NAME"
            :value="item.ID"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="状态" prop="STATUS">
        <el-select
          :model-value="searchCondition.STATUS"
          placeholder="请选择状态"
          clearable
          class="w-[120px]!"
          @update:model-value="updateField('STATUS', $event)"
        >
          <el-option label="未审核" value="0" />
          <el-option label="待启动" value="1" />
          <el-option label="试销" value="2" />
          <el-option label="正常" value="3" />
          <el-option label="到期" value="4" />
          <el-option label="终止" value="5" />
          <el-option label="清退" value="6" />
          <el-option label="审批中" value="7" />
        </el-select>
      </el-form-item>

      <!-- 高级搜索条件 -->
      <template v-if="showAdvancedSearch">
        <el-form-item label="销售部门" prop="OU_ID_SELL">
          <el-select
            :model-value="searchCondition.OU_ID_SELL"
            placeholder="请选择销售部门"
            clearable
            class="w-[150px]!"
            @update:model-value="updateField('OU_ID_SELL', $event)"
          >
            <el-option
              v-for="item in sellDeptList"
              :key="item.ID"
              :label="item.NAME"
              :value="item.ID"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="手工合同号" prop="Ori_Cont_No">
          <el-input
            :model-value="searchCondition.Ori_Cont_No"
            placeholder="请输入手工合同号"
            clearable
            class="w-[170px]!"
            @update:model-value="updateField('Ori_Cont_No', $event)"
          />
        </el-form-item>

        <el-form-item label="品牌ID" prop="BrandID">
          <el-input
            :model-value="searchCondition.BrandID"
            placeholder="请输入品牌ID"
            clearable
            class="w-[150px]!"
            @update:model-value="updateField('BrandID', $event)"
          />
        </el-form-item>

        <el-form-item label="商品代码" prop="CommoCode">
          <el-input
            :model-value="searchCondition.CommoCode"
            placeholder="请输入商品代码"
            clearable
            class="w-[150px]!"
            @update:model-value="updateField('CommoCode', $event)"
          />
        </el-form-item>

        <el-form-item label="合同期间" prop="contractPeriod">
          <el-date-picker
            :model-value="[
              searchCondition.Cont_Start1,
              searchCondition.Cont_End1
            ]"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            class="w-[240px]!"
            @update:model-value="handleDateRangeChange"
          />
        </el-form-item>

        <el-form-item label="录入时间" prop="inputDate">
          <el-date-picker
            :model-value="[
              searchCondition.INPUT_DATE_S,
              searchCondition.INPUT_DATE_E
            ]"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            class="w-[320px]!"
            @update:model-value="handleInputDateRangeChange"
          />
        </el-form-item>
      </template>

      <!-- 操作按钮 -->
      <el-form-item>
        <PermissionButton
          menu-path="/my-page/lease-contract"
          button-key="view"
          type="primary"
          :icon="useRenderIcon('ri:search-line')"
          :loading="loading"
          @click="handleSearch"
        >
          搜索
        </PermissionButton>
        <el-button :icon="useRenderIcon('ep:refresh')" @click="handleReset">
          重置
        </el-button>
        <el-button
          type="info"
          :icon="
            useRenderIcon(showAdvancedSearch ? 'ep:arrow-up' : 'ep:arrow-down')
          "
          @click="toggleAdvanced"
        >
          {{ showAdvancedSearch ? "收起" : "展开" }}
        </el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref } from "vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import PermissionButton from "@/components/PermissionButton/index.vue";

// Props
const props = defineProps({
  searchCondition: {
    type: Object,
    required: true
  },
  deptList: {
    type: Array,
    default: () => []
  },
  projectList: {
    type: Array,
    default: () => []
  },
  sellDeptList: {
    type: Array,
    default: () => []
  },
  showAdvancedSearch: {
    type: Boolean,
    default: false
  },
  loading: {
    type: Boolean,
    default: false
  }
});

// Emits
const emit = defineEmits([
  "search",
  "reset",
  "toggle-advanced",
  "project-change",
  "update-field"
]);

const formRef = ref();

// 方法
const updateField = (field, value) => {
  emit("update-field", field, value);
};

const handleSearch = () => {
  emit("search");
};

const handleReset = () => {
  if (formRef.value) {
    formRef.value.resetFields();
  }
  emit("reset");
};

const toggleAdvanced = () => {
  emit("toggle-advanced");
};

const handleDateRangeChange = dates => {
  if (dates && dates.length === 2) {
    updateField("Cont_Start1", dates[0]);
    updateField("Cont_End1", dates[1]);
  } else {
    updateField("Cont_Start1", "");
    updateField("Cont_End1", "");
  }
};

const handleInputDateRangeChange = dates => {
  if (dates && dates.length === 2) {
    updateField("INPUT_DATE_S", dates[0]);
    updateField("INPUT_DATE_E", dates[1]);
  } else {
    updateField("INPUT_DATE_S", "");
    updateField("INPUT_DATE_E", "");
  }
};
</script>

<style lang="scss" scoped>
.search-form-container {
  margin-bottom: 16px;
}

.search-form {
  :deep(.el-form-item) {
    margin-bottom: 12px;
  }

  :deep(.el-form-item__label) {
    font-weight: 500;
    color: var(--el-text-color-primary);
  }

  :deep(.el-input__wrapper) {
    border-radius: 6px;
  }

  :deep(.el-select .el-input__wrapper) {
    border-radius: 6px;
  }

  :deep(.el-date-editor) {
    border-radius: 6px;
  }
}

/* Tailwind CSS 类名样式 */
.w-\[120px\]\! {
  width: 120px !important;
}

.w-\[150px\]\! {
  width: 150px !important;
}

.w-\[170px\]\! {
  width: 170px !important;
}

.w-\[200px\]\! {
  width: 200px !important;
}

.w-\[240px\]\! {
  width: 240px !important;
}

.w-\[320px\]\! {
  width: 320px !important;
}

.w-full {
  width: 100%;
}

.pl-8 {
  padding-left: 2rem;
}

.pt-\[12px\] {
  padding-top: 12px;
}

.overflow-auto {
  overflow: auto;
}

.bg-bg_color {
  background-color: var(--el-bg-color);
}
</style>
