<template>
  <el-dialog
    :title="`${t('systemMgmt.dept.assignLeaderTitle')} - ${dept?.deptName}`"
    :model-value="modelValue"
    @update:model-value="handleClose"
    width="600px"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <div class="leader-assign-content">
      <div class="dept-info">
        <el-descriptions :column="2" border>
          <el-descriptions-item :label="t('systemMgmt.dept.deptName')">
            {{ dept?.deptName }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('systemMgmt.dept.deptCode')">
            {{ dept?.deptCode || t('systemMgmt.dept.notSet') }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <el-form
        ref="formRef"
        :model="formData"
        :rules="formRules"
        label-width="120px"
        class="leader-form"
      >
        <el-form-item :label="t('systemMgmt.dept.selectUser')" prop="userId">
          <el-select
            v-model="formData.userId"
            :placeholder="t('systemMgmt.dept.selectLeaderPlaceholder')"
            filterable
            clearable
            style="width: 100%"
          >
            <el-option
              v-for="user in userOptions"
              :key="user.id"
              :label="user.realname || user.username"
              :value="user.id"
            >
              <div class="user-option">
                <div class="user-info">
                  <div class="user-name">{{ user.realname || user.username }}</div>
                  <div class="user-detail">
                    {{ user.username }} | {{ user.deptName || t('systemMgmt.dept.notAssigned') }}
                  </div>
                </div>
              </div>
            </el-option>
          </el-select>
          <div class="form-tip">
            <Icon name="Info" :size="16" />
            {{ t('systemMgmt.dept.leaderPermTip') }}
          </div>
        </el-form-item>

        <el-form-item :label="t('systemMgmt.dept.positionDesc')" prop="position">
          <el-input
            v-model="formData.position"
            :placeholder="t('systemMgmt.dept.positionPlaceholder')"
            maxlength="100"
            show-word-limit
          />
        </el-form-item>

        <el-form-item :label="t('systemMgmt.dept.leaderPhone')" prop="phone">
          <el-input
            v-model="formData.phone"
            :placeholder="t('systemMgmt.dept.phonePlaceholder')"
            maxlength="20"
          />
        </el-form-item>

        <el-form-item :label="t('systemMgmt.dept.effectiveTime')" prop="effectiveDate">
          <el-date-picker
            v-model="formData.effectiveDate"
            type="date"
            :placeholder="t('systemMgmt.dept.effectiveTimePlaceholder')"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
          <div class="form-tip">
            <Icon name="Info" :size="16" />
            {{ t('systemMgmt.dept.effectiveTimeTip') }}
          </div>
        </el-form-item>
      </el-form>

      <div class="history-section">
        <h4>{{ t('systemMgmt.dept.leaderHistory') }}</h4>
        <el-timeline v-if="leaderHistory.length > 0" class="leader-timeline">
          <el-timeline-item
            v-for="(record, index) in leaderHistory"
            :key="record.id"
            :timestamp="record.assignTime"
            :type="index === 0 ? 'primary' : 'info'"
          >
            <div class="leader-record">
              <div class="leader-name">{{ record.userName }}</div>
              <div class="leader-detail">
                <span class="position" v-if="record.position">{{ record.position }}</span>
                <span class="phone" v-if="record.phone">{{ record.phone }}</span>
              </div>
            </div>
          </el-timeline-item>
        </el-timeline>
        <div v-else class="empty-history">
          <el-empty :description="t('systemMgmt.dept.noLeaderHistory')" />
        </div>
      </div>
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleClose">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitLoading">
          {{ t('systemMgmt.dept.confirmAssign') }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import Icon from '@/components/Icon/index.vue'
import { userApi } from '@/api/system/user'
import { deptApi } from '@/api/system/dept'

const { t } = useI18n()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  dept: {
    type: Object,
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitLoading = ref(false)
const userOptions = ref([])
const leaderHistory = ref([])

const formData = reactive({
  deptId: null,
  userId: null,
  position: '',
  phone: '',
  effectiveDate: ''
})

const formRules = computed(() => ({
  userId: [
    { required: true, message: t('systemMgmt.dept.selectLeaderPlaceholder'), trigger: 'change' }
  ]
}))

const fetchUsers = async () => {
  try {
    const response = await userApi.getUserList({ pageSize: 1000 })
    if (response.code === 200) {
      userOptions.value = response.data.rows || []
    } else {
      ElMessage.error(response.message || t('systemMgmt.user.fetchFailed'))
    }
  } catch (error) {
    console.error('Failed to fetch user list:', error)
    ElMessage.error(t('systemMgmt.user.fetchFailed'))
  }
}

const fetchLeaderHistory = async () => {
  if (!props.dept?.id) return

  try {
    const response = await deptApi.getLeaderHistory(props.dept.id)
    if (response.code === 200) {
      leaderHistory.value = response.data || []
    }
  } catch (error) {
    console.error('Failed to fetch leader history:', error)
  }
}

watch(
  () => props.modelValue,
  async (visible) => {
    if (visible && props.dept) {
      formData.deptId = props.dept.id
      await fetchUsers()
      await fetchLeaderHistory()

      if (props.dept.leader) {
        const existingUser = userOptions.value.find(
          user => user.realname === props.dept.leader || user.username === props.dept.leader
        )
        if (existingUser) {
          formData.userId = existingUser.id
          formData.phone = existingUser.phone || props.dept.phone
        }
      }
    }
  }
)

const handleClose = () => {
  emit('update:modelValue', false)
  resetForm()
}

const resetForm = () => {
  Object.assign(formData, {
    deptId: null,
    userId: null,
    position: '',
    phone: '',
    effectiveDate: ''
  })
  formRef.value?.clearValidate()
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()

    submitLoading.value = true

    const response = await deptApi.assignLeader({
      deptId: props.dept.id,
      userId: formData.userId,
      position: formData.position,
      phone: formData.phone,
      effectiveDate: formData.effectiveDate
    })

    if (response.code === 200) {
      ElMessage.success(t('systemMgmt.dept.assignSuccess'))
      emit('success')
    } else {
      ElMessage.error(response.message || t('systemMgmt.dept.assignFailed'))
    }
  } catch (error) {
    console.error('Failed to assign leader:', error)
    ElMessage.error(t('systemMgmt.dept.assignFailed'))
  } finally {
    submitLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.leader-assign-content {
  .dept-info {
    margin-bottom: 24px;
  }

  .leader-form {
    .el-form-item {
      margin-bottom: 24px;

      .form-tip {
        display: flex;
        align-items: flex-start;
        gap: 6px;
        margin-top: 8px;
        font-size: 13px;
        color: var(--text-secondary);
        line-height: 1.5;

        .el-icon {
          margin-top: 2px;
          flex-shrink: 0;
        }
      }
    }

    .user-option {
      width: 100%;

      .user-info {
        .user-name {
          font-size: 14px;
          font-weight: 500;
          color: var(--text-primary);
          margin-bottom: 2px;
        }

        .user-detail {
          font-size: 12px;
          color: var(--text-secondary);
        }
      }
    }
  }

  .history-section {
    margin-top: 24px;
    padding-top: 24px;
    border-top: 1px solid var(--border-base);

    h4 {
      margin: 0 0 16px 0;
      font-size: 16px;
      font-weight: 500;
      color: var(--text-primary);
    }

    .leader-timeline {
      max-height: 300px;
      overflow-y: auto;
    }

    .leader-record {
      .leader-name {
        font-size: 14px;
        font-weight: 500;
        color: var(--text-primary);
        margin-bottom: 4px;
      }

      .leader-detail {
        .position,
        .phone {
          display: inline-block;
          font-size: 13px;
          color: var(--text-secondary);
          margin-right: 12px;

          &::before {
            content: '|';
            margin-right: 8px;
            color: var(--text-placeholder);
          }

          &:first-child::before {
            display: none;
          }
        }
      }
    }

    .empty-history {
      text-align: center;
      padding: 40px 0;
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}
</style>
