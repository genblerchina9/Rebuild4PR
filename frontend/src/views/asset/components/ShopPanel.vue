<template>
  <div class="shop-panel">
    <div class="panel-header">
      <h4 class="panel-title">
        <span>{{ currentFloorName }}</span>
        <span class="panel-subtitle">{{ t('asset.shop.title') }}</span>
      </h4>
      <div class="header-actions">
        <el-button-group>
          <el-button
            :type="viewMode === 'visual' ? 'primary' : ''"
            icon="Grid"
            @click="viewMode = 'visual'"
          >
            {{ t('asset.shop.visualView') }}
          </el-button>
          <el-button
            :type="viewMode === 'list' ? 'primary' : ''"
            icon="List"
            @click="viewMode = 'list'"
          >
            {{ t('asset.shop.listView') }}
          </el-button>
        </el-button-group>
        <el-button
          type="primary"
          icon="Plus"
          @click="handleAdd"
          v-hasPermi="['asset:shop:create']"
        >
          {{ t('asset.shop.addShop') }}
        </el-button>
      </div>
    </div>

    <div class="panel-content">
      <!-- 统计信息 -->
      <div class="shop-statistics" v-if="statistics.totalShops > 0">
        <div class="stat-item">
          <span class="stat-label">{{ t('asset.shop.statTotal') }}</span>
          <span class="stat-value">{{ statistics.totalShops }}</span>
        </div>
        <div class="stat-item stat-available">
          <span class="stat-label">{{ t('asset.shop.statAvailable') }}</span>
          <span class="stat-value">{{ statistics.availableShops }}</span>
        </div>
        <div class="stat-item stat-rented">
          <span class="stat-label">{{ t('asset.shop.statRented') }}</span>
          <span class="stat-value">{{ statistics.rentedShops }}</span>
        </div>
        <div class="stat-item stat-maintenance">
          <span class="stat-label">{{ t('asset.shop.statMaintenance') }}</span>
          <span class="stat-value">{{ statistics.maintenanceShops }}</span>
        </div>
        <div class="stat-item stat-reserved">
          <span class="stat-label">{{ t('asset.shop.statReserved') }}</span>
          <span class="stat-value">{{ statistics.reservedShops }}</span>
        </div>
      </div>

      <!-- 图形视图 -->
      <div class="shop-visual-view" v-show="viewMode === 'visual'">
        <ShopVisual
          ref="shopVisualRef"
          :floor-id="floorId"
          :shops="shops"
          @shop-edit="handleEdit"
          @shop-delete="handleDelete"
        />
      </div>

      <!-- 列表视图 -->
      <div class="shop-list-view" v-show="viewMode === 'list'">
        <el-table
          v-loading="loading"
          :data="shops"
          @selection-change="handleSelectionChange"
          height="100%"
        >
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column :label="t('asset.shop.name')" prop="shopName" min-width="120" sortable show-overflow-tooltip />
          <el-table-column :label="t('asset.shop.code')" prop="shopCode" width="100" sortable show-overflow-tooltip />
          <el-table-column :label="t('common.type')" prop="shopType" width="80">
            <template #default="{ row }">
              <el-tag :type="getShopTypeColor(row.shopType)" size="small">
                {{ getShopTypeLabel(row.shopType) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('asset.shop.area')" prop="area" width="80" sortable />
          <el-table-column :label="t('asset.shop.rentableArea')" prop="rentableArea" width="100" sortable />
          <el-table-column :label="t('common.status')" prop="status" width="80">
            <template #default="{ row }">
              <el-tag :type="getStatusColor(row.status)" size="small">
                {{ getStatusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('asset.shop.position')" prop="position" show-overflow-tooltip />
          <el-table-column :label="t('common.operation')" width="100" fixed="right" align="center">
            <template #default="{ row }">
              <div class="op-cell">
                <el-button link type="primary" size="small" @click="handleEdit(row)" v-hasPermi="['asset:shop:update']">{{ t('common.edit') }}</el-button>
                <el-dropdown trigger="click" @command="(cmd) => handleCommand(cmd, row)">
                  <el-button link type="info" size="small" class="op-more">
                    <Icon name="MoreVertical" :size="14" />
                  </el-button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="delete" v-if="hasAnyPermission(['asset:shop:delete'])">
                        <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--el-color-danger);" />
                        {{ t('common.delete') }}
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
</template>

<script setup name="ShopPanel">
import { ref, computed, watch, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import Icon from '@/components/Icon/index.vue'
import { getShopsByFloorId, deleteShop as apiDeleteShop, getFloorShopStatistics } from '@/api/asset/shop'

const { t } = useI18n()
import { getFloorById } from '@/api/asset/floor'
import ShopVisual from './ShopVisual.vue'
import { hasAnyPermission } from '@/utils/auth'

const props = defineProps({
  buildingId: {
    type: [String, Number],
    default: null
  },
  floorId: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['shop-add', 'shop-edit', 'shop-delete'])

// 状态
const loading = ref(false)
const viewMode = ref('visual')
const selectedIds = ref([])
const shops = ref([])
const statistics = ref({
  totalShops: 0,
  availableShops: 0,
  rentedShops: 0,
  maintenanceShops: 0,
  reservedShops: 0
})
const currentFloorName = ref('')

// 计算属性
const shopVisualRef = ref(null)

// 加载铺位列表
function loadShops() {
  if (!props.floorId) {
    shops.value = []
    return
  }

  loading.value = true
  getShopsByFloorId(props.floorId)
    .then(response => {
      shops.value = response.data || []
      loadStatistics()
      loadFloorInfo()
    })
    .catch(() => {
      shops.value = []
    })
    .finally(() => {
      loading.value = false
    })
}

// 加载统计信息
function loadStatistics() {
  if (!props.floorId) {
    return
  }

  getFloorShopStatistics(props.floorId)
    .then(response => {
      statistics.value = response.data || {
        totalShops: 0,
        availableShops: 0,
        rentedShops: 0,
        maintenanceShops: 0,
        reservedShops: 0
      }
    })
}

// 加载楼层信息
function loadFloorInfo() {
  if (!props.floorId) {
    currentFloorName.value = ''
    return
  }

  getFloorById(props.floorId)
    .then(response => {
      currentFloorName.value = response.data?.floorName || ''
    })
}

// 选择变化
function handleSelectionChange(selection) {
  selectedIds.value = selection.map(item => item.id)
}

// 新增铺位
function handleAdd() {
  if (!props.floorId) {
    return
  }
  emit('shop-add')
}

// 编辑铺位
function handleEdit(shop) {
  emit('shop-edit', shop)
}

// 删除铺位
function handleDelete(shop) {
  emit('shop-delete', shop)
}

// 操作列命令分发
function handleCommand(cmd, row) {
  switch (cmd) {
    case 'delete':
      handleDelete(row)
      break
  }
}

// 删除铺位
function handleDeleteShop(id) {
  loading.value = true
  apiDeleteShop(id)
    .then(() => {
      loadShops()
    })
    .finally(() => {
      loading.value = false
    })
}

// 获取铺位类型颜色
function getShopTypeColor(type) {
  const colors = {
    RETAIL: '',
    FOOD: 'success',
    ENTERTAINMENT: 'warning',
    SERVICE: 'info'
  }
  return colors[type] || ''
}

// 获取铺位类型标签
function getShopTypeLabel(type) {
  const labels = {
    RETAIL: t('asset.shop.typeRetail'),
    FOOD: t('asset.shop.typeFood'),
    ENTERTAINMENT: t('asset.shop.typeEntertainment'),
    SERVICE: t('asset.shop.typeService')
  }
  return labels[type] || type
}

// 获取状态颜色
function getStatusColor(status) {
  const colors = {
    AVAILABLE: 'success',
    RENTED: 'primary',
    MAINTENANCE: 'warning',
    RESERVED: 'info'
  }
  return colors[status] || ''
}

// 获取状态标签
function getStatusLabel(status) {
  const labels = {
    AVAILABLE: t('asset.shop.statusAvailable'),
    RENTED: t('asset.shop.statusRented'),
    MAINTENANCE: t('asset.shop.statusMaintenance'),
    RESERVED: t('asset.shop.statusReserved')
  }
  return labels[status] || status
}

// 刷新
function refresh() {
  loadShops()
}

// 监听楼层变化
watch(() => props.floorId, () => {
  loadShops()
})

// 暴露方法给父组件
defineExpose({
  refresh,
  deleteShop: handleDeleteShop
})

onMounted(() => {
  if (props.floorId) {
    loadShops()
  }
})
</script>

<style scoped lang="scss">
.shop-panel {
  display: flex;
  flex-direction: column;
  height: 100%;

  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 16px;
    border-bottom: 1px solid var(--border-base);

    .panel-title {
      margin: 0;
      font-size: 16px;
      font-weight: 600;
      color: var(--text-primary);

      .panel-subtitle {
        margin-left: 8px;
        font-size: 14px;
        font-weight: normal;
        color: var(--text-secondary);
      }
    }
  }

  .panel-content {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;

    .shop-statistics {
      display: flex;
      gap: 16px;
      padding: 16px;
      background: var(--bg-section);
      border-bottom: 1px solid var(--border-base);

      .stat-item {
        display: flex;
        flex-direction: column;
        align-items: center;
        padding: 8px 16px;
        background: var(--bg-card);
        border-radius: 4px;

        .stat-label {
          font-size: 12px;
          color: var(--text-secondary);
        }

        .stat-value {
          font-size: 18px;
          font-weight: 600;
          color: var(--text-primary);
        }

        &.stat-available .stat-value { color: #67c23a; }
        &.stat-rented .stat-value { color: var(--primary); }
        &.stat-maintenance .stat-value { color: #e6a23c; }
        &.stat-reserved .stat-value { color: var(--text-secondary); }
      }
    }

    .shop-visual-view {
      flex: 1;
      overflow: hidden;
    }

    .shop-list-view {
      flex: 1;
      overflow: hidden;
      padding: 16px;
    }
  }

  .op-cell {
    display: inline-flex;
    align-items: center;
    gap: 2px;
  }

  .op-more {
    padding: 2px 4px !important;
  }
}
</style>
