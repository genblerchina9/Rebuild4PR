<template>
  <el-form :inline="true" class="report-filter" @submit.prevent>
    <!-- 时间范围 -->
    <el-form-item v-if="showDateRange" :label="dateLabel">
      <el-date-picker
        v-if="dateType === 'monthrange'"
        v-model="dateRange"
        type="monthrange"
        range-separator="至"
        start-placeholder="开始月份"
        end-placeholder="结束月份"
        value-format="YYYY-MM"
        style="width: 240px"
        :teleported="false"
        @change="handleChange"
      />
      <el-date-picker
        v-else-if="dateType === 'month'"
        v-model="singleMonth"
        type="month"
        :placeholder="monthPlaceholder"
        value-format="YYYY-MM"
        style="width: 160px"
        :teleported="false"
        @change="handleChange"
      />
      <el-date-picker
        v-else
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        style="width: 240px"
        :teleported="false"
        @change="handleChange"
      />
    </el-form-item>

    <!-- 楼栋 -->
    <el-form-item v-if="showBuilding" label="楼栋">
      <el-select
        v-model="buildingId"
        placeholder="全部"
        clearable
        style="width: 130px"
        :teleported="false"
        @change="handleBuildingChange"
      >
        <el-option
          v-for="item in buildingList"
          :key="item.id"
          :label="item.buildingName"
          :value="item.id"
        />
      </el-select>
    </el-form-item>

    <!-- 楼层 -->
    <el-form-item v-if="showFloor" label="楼层">
      <el-select
        v-model="floorId"
        placeholder="全部"
        clearable
        style="width: 120px"
        :teleported="false"
        @change="handleChange"
      >
        <el-option
          v-for="item in floorList"
          :key="item.id"
          :label="item.floorName"
          :value="item.id"
        />
      </el-select>
    </el-form-item>

    <!-- 业态 -->
    <el-form-item v-if="showBizType" label="业态">
      <el-select
        v-model="businessType"
        placeholder="全部"
        clearable
        style="width: 120px"
        :teleported="false"
        @change="handleChange"
      >
        <el-option
          v-for="item in bizTypeList"
          :key="item.id"
          :label="item.typeName"
          :value="item.typeCode"
        />
      </el-select>
    </el-form-item>

    <!-- 自定义插槽（铺位状态、到期范围等） -->
    <slot name="extra" />

    <!-- 按钮组 -->
    <el-form-item>
      <el-button v-if="showSearch" type="primary" @click="handleSearch">
        <Icon name="Search" :size="14" />
        查询
      </el-button>
      <el-button v-if="showExport" @click="$emit('export')">
        <Icon name="Download" :size="14" />
        导出
      </el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'
import { getActiveBusinessTypes } from '@/api/system/businessType'
import Icon from '@/components/Icon/index.vue'

const props = defineProps({
  /** 时间选择器类型: monthrange | month | daterange */
  dateType: { type: String, default: 'monthrange' },
  /** 是否显示时间选择器 */
  showDateRange: { type: Boolean, default: true },
  /** 时间标签 */
  dateLabel: { type: String, default: '统计月份' },
  /** month 模式 placeholder */
  monthPlaceholder: { type: String, default: '选择月份' },
  /** 是否显示楼栋 */
  showBuilding: { type: Boolean, default: false },
  /** 是否显示楼层 */
  showFloor: { type: Boolean, default: false },
  /** 是否显示业态 */
  showBizType: { type: Boolean, default: false },
  /** 是否显示导出按钮 */
  showExport: { type: Boolean, default: true },
  /** 是否显示查询按钮 */
  showSearch: { type: Boolean, default: true }
})

const emit = defineEmits(['search', 'export'])

// 筛选值
const dateRange = ref(null)
const singleMonth = ref(null)
const buildingId = ref(null)
const floorId = ref(null)
const businessType = ref(null)

// 下拉列表数据
const buildingList = ref([])
const floorList = ref([])
const bizTypeList = ref([])

/** 获取筛选参数 */
function getParams() {
  const params = {}
  if (props.dateType === 'month') {
    if (singleMonth.value) params.currentMonth = singleMonth.value
  } else {
    if (dateRange.value && dateRange.value.length === 2) {
      params.startMonth = dateRange.value[0]
      params.endMonth = dateRange.value[1]
      if (props.dateType === 'daterange') {
        params.startDate = dateRange.value[0]
        params.endDate = dateRange.value[1]
        delete params.startMonth
        delete params.endMonth
      }
    }
  }
  if (buildingId.value) params.buildingId = buildingId.value
  if (floorId.value) params.floorId = floorId.value
  if (businessType.value) params.businessType = businessType.value
  return params
}

/** 楼栋变化 → 加载楼层 */
async function handleBuildingChange(val) {
  floorId.value = null
  floorList.value = []
  if (val) {
    try {
      const res = await getFloorsByBuildingId(val)
      floorList.value = res.data || []
    } catch (e) {
      console.error('加载楼层失败:', e)
    }
  }
  handleChange()
}

function handleChange() {
  emit('search', getParams())
}

function handleSearch() {
  emit('search', getParams())
}

// 暴露 getParams 供父组件调用
defineExpose({ getParams })

onMounted(async () => {
  const tasks = []
  if (props.showBuilding) {
    tasks.push(
      getBuildingList().then(res => { buildingList.value = res.data || [] }).catch(() => {})
    )
  }
  if (props.showBizType) {
    tasks.push(
      getActiveBusinessTypes().then(res => { bizTypeList.value = res.data || [] }).catch(() => {})
    )
  }
  await Promise.all(tasks)
})
</script>

<style lang="scss" scoped>
.report-filter {
  margin-bottom: 16px;
  padding: 12px 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: 8px;
}
</style>
