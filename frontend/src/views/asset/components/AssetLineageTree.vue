<template>
  <el-dialog
    :title="t('asset.splitMerge.lineage.title')"
    v-model="dialogVisible"
    width="600px"
    destroy-on-close
  >
    <div v-loading="loading" class="lineage-tree-content">
      <template v-if="treeData">
        <!-- 父级链 -->
        <div v-if="treeData.parents && treeData.parents.length" class="lineage-section">
          <h4>{{ t('asset.splitMerge.lineage.parent') }}</h4>
          <el-tree
            :data="treeData.parents"
            :props="treeProps"
            default-expand-all
            node-key="assetId"
          >
            <template #default="{ data }">
              <span class="tree-node">
                <span class="node-name">{{ data.assetName || data.assetCode }}</span>
                <el-tag size="small" type="info" style="margin-left: 8px">{{ data.assetCode }}</el-tag>
                <el-tag v-if="data.changeType" size="small" style="margin-left: 4px">
                  {{ data.changeType === 'SPLIT' ? t('asset.splitMerge.actions.split') : t('asset.splitMerge.actions.merge') }}
                </el-tag>
              </span>
            </template>
          </el-tree>
        </div>

        <!-- 当前节点 -->
        <div class="lineage-section current-node">
          <h4>{{ treeData.assetName || treeData.assetCode }}</h4>
          <el-tag size="small" style="margin-left: 8px">{{ treeData.assetCode }}</el-tag>
        </div>

        <!-- 子级链 -->
        <div v-if="treeData.children && treeData.children.length" class="lineage-section">
          <h4>{{ t('asset.splitMerge.lineage.child') }}</h4>
          <el-tree
            :data="treeData.children"
            :props="treeProps"
            default-expand-all
            node-key="assetId"
          >
            <template #default="{ data }">
              <span class="tree-node">
                <span class="node-name">{{ data.assetName || data.assetCode }}</span>
                <el-tag size="small" type="info" style="margin-left: 8px">{{ data.assetCode }}</el-tag>
                <el-tag v-if="data.changeType" size="small" style="margin-left: 4px">
                  {{ data.changeType === 'SPLIT' ? t('asset.splitMerge.actions.split') : t('asset.splitMerge.actions.merge') }}
                </el-tag>
              </span>
            </template>
          </el-tree>
        </div>

        <div v-if="(!treeData.parents || !treeData.parents.length) && (!treeData.children || !treeData.children.length)" class="no-data">
          {{ t('asset.splitMerge.lineage.noData') }}
        </div>
      </template>
    </div>

    <template #footer>
      <el-button @click="dialogVisible = false">{{ t('common.close') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { getLineageTree } from '@/api/asset/lineage'

const { t } = useI18n()

const dialogVisible = ref(false)
const loading = ref(false)
const treeData = ref(null)

const treeProps = {
  children: 'children',
  label: 'assetName'
}

async function open(assetType, assetId) {
  dialogVisible.value = true
  loading.value = true
  treeData.value = null
  try {
    const res = await getLineageTree(assetType, assetId)
    if (res.code === 200) {
      treeData.value = res.data
    } else {
      ElMessage.warning(res.message || '查询失败')
    }
  } catch (error) {
    console.error('Load lineage failed', error)
    ElMessage.error('溯源查询失败：' + (error.message || '网络错误'))
  } finally {
    loading.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.lineage-tree-content { min-height: 200px; }
.lineage-section { margin-bottom: 16px; }
.lineage-section h4 { margin: 0 0 8px; font-size: 14px; color: #303133; }
.current-node { padding: 8px 12px; background: #f0f9eb; border-radius: 4px; display: flex; align-items: center; }
.tree-node { display: flex; align-items: center; }
.node-name { font-size: 13px; }
.no-data { text-align: center; color: #909399; padding: 40px 0; }
</style>
