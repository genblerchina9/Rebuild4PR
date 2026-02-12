<template>
  <!-- 总公司用户: 下拉选择门店 -->
  <el-select
    v-if="userStore.orgLevel === '1' || userStore.orgLevel === 1"
    :model-value="modelValue"
    placeholder="选择项目/门店"
    clearable
    filterable
    :teleported="false"
    @update:model-value="handleChange"
    @clear="handleClear"
  >
    <el-option
      v-for="org in orgList"
      :key="org.id"
      :label="org.orgName"
      :value="org.id"
    />
  </el-select>
  <!-- 门店用户: 只读显示 -->
  <span v-else class="org-readonly">{{ userStore.orgName || '--' }}</span>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '@/stores/user'
import { getOrgsByLevel } from '@/api/organization'

defineOptions({ name: 'OrgSelector' })

const props = defineProps({
  modelValue: {
    type: [String, Number],
    default: null
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const userStore = useUserStore()
const orgList = ref([])

function handleChange(val) {
  emit('update:modelValue', val)
  const org = orgList.value.find(o => o.id == val) || null
  emit('change', org)
}

function handleClear() {
  emit('update:modelValue', null)
  emit('change', null)
}

async function loadOrgList() {
  try {
    const { data } = await getOrgsByLevel(2)
    orgList.value = data || []
  } catch (e) {
    console.warn('OrgSelector: 加载门店列表失败', e)
    orgList.value = []
  }
}

onMounted(() => {
  const level = String(userStore.orgLevel)
  if (level === '1') {
    // 总公司用户: 加载门店列表
    loadOrgList()
  } else {
    // 门店用户: 自动锁定为当前 orgId
    emit('update:modelValue', userStore.orgId)
    emit('change', {
      id: userStore.orgId,
      orgName: userStore.orgName,
      orgCode: userStore.orgCode
    })
  }
})
</script>

<style scoped>
.org-readonly {
  display: inline-block;
  font-size: 14px;
  color: var(--el-text-color-regular);
  line-height: 32px;
}
</style>
