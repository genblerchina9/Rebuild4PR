<template>
  <div class="dashboard-container">
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="welcome-card">
          <div class="welcome-content">
            <h1>{{ t('dashboard.welcome') }}</h1>
            <p>{{ t('dashboard.subtitle') }}</p>
            <div class="user-info">
              <el-avatar :size="80" :src="userStore.avatar" />
              <div class="user-details">
                <h3>{{ userStore.displayName }}</h3>
                <p>{{ userStore.email }}</p>
                <p>{{ userStore.deptName }}</p>
              </div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="6" v-for="stat in statistics" :key="stat.title">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon" :style="{ backgroundColor: stat.color }">
              <el-icon :size="32"><component :is="stat.icon" /></el-icon>
            </div>
            <div class="stat-info">
              <h3>{{ stat.value }}</h3>
              <p>{{ stat.title }}</p>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>{{ t('dashboard.systemStatus') }}</span>
          </template>
          <div class="chart-container">
            <div class="status-item" v-for="status in systemStatus" :key="status.name">
              <div class="status-indicator" :class="status.type"></div>
              <span>{{ status.name }}</span>
              <span>{{ status.value }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>{{ t('dashboard.quickActions') }}</span>
          </template>
          <div class="quick-actions">
            <el-button
              type="primary"
              v-for="action in quickActions"
              :key="action.name"
              @click="handleQuickAction(action)"
              style="margin: 5px;"
            >
              <el-icon><component :is="action.icon" /></el-icon>
              {{ action.name }}
            </el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import {
  House,
  User,
  Setting,
  Document,
  Money,
  Monitor,
  DataBoard,
  Plus
} from '@element-plus/icons-vue'

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()

// 统计数据
const statistics = computed(() => [
  {
    title: t('dashboard.totalAssets'),
    value: '128',
    icon: 'House',
    color: '#409EFF'
  },
  {
    title: t('dashboard.occupancyRate'),
    value: '85%',
    icon: 'Monitor',
    color: '#67C23A'
  },
  {
    title: t('dashboard.monthlyIncome'),
    value: '¥125,000',
    icon: 'Money',
    color: '#E6A23C'
  },
  {
    title: t('dashboard.maintenanceOrders'),
    value: '12',
    icon: 'Setting',
    color: '#F56C6C'
  }
])

// 系统状态
const systemStatus = computed(() => [
  { name: t('dashboard.dbConnection'), value: t('dashboard.statusNormal'), type: 'success' },
  { name: t('dashboard.serverStatus'), value: t('dashboard.statusNormal'), type: 'success' },
  { name: t('dashboard.backupService'), value: t('dashboard.statusRunning'), type: 'warning' },
  { name: t('dashboard.cacheService'), value: t('dashboard.statusNormal'), type: 'success' }
])

// 快速操作
const quickActions = computed(() => [
  { name: t('dashboard.addUser'), icon: 'User', path: '/system/user' },
  { name: t('dashboard.addAsset'), icon: 'House', path: '/asset/shop' },
  { name: t('dashboard.createContract'), icon: 'Document', path: '/contract/rent' },
  { name: t('dashboard.generateReport'), icon: 'DataBoard', path: '/report/dashboard' }
])

// 处理快速操作
const handleQuickAction = (action) => {
  router.push(action.path)
}

// 页面加载时获取用户信息
onMounted(async () => {
  try {
    if (userStore.token && !userStore.username) {
      await userStore.getInfo()
    }
  } catch (error) {
    console.error('获取用户信息失败:', error)
  }
})
</script>

<style lang="scss" scoped>
.dashboard-container {
  padding: 20px;
  background-color: #f0f2f5;
  min-height: 100vh;
}

.welcome-card {
  .welcome-content {
    text-align: center;
    padding: 40px 20px;

    h1 {
      font-size: 28px;
      color: #303133;
      margin-bottom: 10px;
    }

    p {
      font-size: 16px;
      color: #909399;
      margin-bottom: 30px;
    }

    .user-info {
      display: flex;
      align-items: center;
      justify-content: center;
      margin-top: 30px;

      .user-details {
        margin-left: 20px;
        text-align: left;

        h3 {
          font-size: 18px;
          color: #303133;
          margin-bottom: 5px;
        }

        p {
          font-size: 14px;
          color: #606266;
          margin: 3px 0;
        }
      }
    }
  }
}

.stat-card {
  .stat-content {
    display: flex;
    align-items: center;
    padding: 20px;

    .stat-icon {
      width: 64px;
      height: 64px;
      border-radius: 50%;
      display: flex;
      align-items: center;
      justify-content: center;
      margin-right: 20px;

      .el-icon {
        color: white;
      }
    }

    .stat-info {
      flex: 1;

      h3 {
        font-size: 24px;
        font-weight: bold;
        color: #303133;
        margin: 0 0 5px 0;
      }

      p {
        font-size: 14px;
        color: #606266;
        margin: 0;
      }
    }
  }
}

.chart-card {
  .chart-container {
    height: 200px;

    .status-item {
      display: flex;
      align-items: center;
      margin-bottom: 15px;

      .status-indicator {
        width: 12px;
        height: 12px;
        border-radius: 50%;
        margin-right: 10px;

        &.success {
          background-color: #67C23A;
        }

        &.warning {
          background-color: #E6A23C;
        }

        &.error {
          background-color: #F56C6C;
        }
      }

      span:first-of-type {
        flex: 1;
        font-size: 14px;
        color: #303133;
      }

      span:last-of-type {
        font-weight: bold;
        color: #409EFF;
      }
    }
  }

  .quick-actions {
    text-align: center;

    .el-button {
      margin: 8px;
    }
  }
}

@media (max-width: 768px) {
  .dashboard-container {
    padding: 10px;
  }

  .stat-card {
    margin-bottom: 20px;
  }

  .welcome-content {
    padding: 20px 10px !important;

    h1 {
      font-size: 24px !important;
    }

    .user-info {
      flex-direction: column;
      text-align: center;

      .user-details {
        margin-left: 0;
        margin-top: 10px;
        text-align: center;
      }
    }
  }
}
</style>
