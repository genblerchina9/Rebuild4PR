<template>
  <div class="invoice-info-container">
    <!-- 无商户ID时提示 -->
    <el-empty v-if="!merchantId" description="请先保存商户基本信息后再录入开票信息" :image-size="60" />
    <template v-else>
    <!-- 操作栏 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain size="small" @click="handleAdd">
          <Plus class="el-icon--left" />新增
        </el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table :data="invoiceList" v-loading="loading" border size="small">
      <el-table-column label="抬头类型" align="center" width="100">
        <template #default="scope">
          <el-tag :type="scope.row.titleType === 1 ? 'primary' : 'success'" size="small">
            {{ scope.row.titleType === 1 ? '企业' : '个人' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="开票抬头" align="left" prop="titleName" min-width="150" show-overflow-tooltip />
      <el-table-column label="税号" align="left" prop="taxNo" min-width="150" show-overflow-tooltip />
      <el-table-column label="联系电话" align="center" prop="phone" width="130" />
      <el-table-column label="接收邮箱" align="left" prop="email" min-width="180" show-overflow-tooltip />
      <el-table-column label="默认" align="center" width="70">
        <template #default="scope">
          <el-tag v-if="scope.row.isDefault === 1" type="success" size="small">是</el-tag>
          <el-tag v-else type="info" size="small">否</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="70">
        <template #default="scope">
          <el-tag :type="scope.row.status === 1 ? 'success' : 'danger'" size="small">
            {{ scope.row.status === 1 ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150" fixed="right">
        <template #default="scope">
          <el-button link type="primary" size="small" @click="handleEdit(scope.row)">编辑</el-button>
          <el-button v-if="scope.row.isDefault !== 1" link type="warning" size="small" @click="handleSetDefault(scope.row)">设为默认</el-button>
          <el-button link type="danger" size="small" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 空状态 -->
    <el-empty v-if="!loading && invoiceList.length === 0" description="暂无开票信息，请点击新增" />

    <!-- 添加/编辑对话框 -->
    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="600px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="抬头类型" prop="titleType">
              <el-radio-group v-model="form.titleType">
                <el-radio :value="1">企业</el-radio>
                <el-radio :value="2">个人</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="开票抬头" prop="titleName">
              <el-input v-model="form.titleName" placeholder="请输入开票抬头名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="form.titleType === 1">
          <el-col :span="24">
            <el-form-item label="税号" prop="taxNo">
              <el-input v-model="form.taxNo" placeholder="请输入纳税人识别号" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="form.titleType === 1">
          <el-col :span="12">
            <el-form-item label="开户银行" prop="bankName">
              <el-input v-model="form.bankName" placeholder="请输入开户银行" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="银行账号" prop="bankAccount">
              <el-input v-model="form.bankAccount" placeholder="请输入银行账号" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="form.titleType === 1">
          <el-col :span="24">
            <el-form-item label="注册地址" prop="address">
              <el-input v-model="form.address" placeholder="请输入注册地址" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="联系电话" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入联系电话" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="接收邮箱" prop="email">
              <el-input v-model="form.email" placeholder="请输入接收发票的邮箱" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="dialogVisible = false">取消</el-button>
      </template>
    </el-dialog>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from 'lucide-vue-next'
import request from '@/utils/request'

const props = defineProps({
  merchantId: {
    type: [String, Number],
    default: null
  }
})

const loading = ref(false)
const invoiceList = ref([])
const dialogVisible = ref(false)
const formRef = ref(null)

const isEdit = ref(false)
const dialogTitle = computed(() => isEdit.value ? '编辑开票信息' : '新增开票信息')

const initForm = () => ({
  id: null,
  merchantId: props.merchantId,
  titleType: 1,
  titleName: '',
  taxNo: '',
  phone: '',
  email: '',
  bankName: '',
  bankAccount: '',
  address: '',
  remark: ''
})

const form = reactive(initForm())

const rules = {
  titleType: [{ required: true, message: '请选择抬头类型', trigger: 'change' }],
  titleName: [{ required: true, message: '请输入开票抬头', trigger: 'blur' }],
  taxNo: [{
    required: true,
    validator: (rule, value, callback) => {
      if (form.titleType === 1 && !value) {
        callback(new Error('企业开票必须填写税号'))
      } else {
        callback()
      }
    },
    trigger: 'blur'
  }],
  email: [{ type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }]
}

// 加载列表
const loadList = async () => {
  if (!props.merchantId) return
  loading.value = true
  try {
    const res = await request({
      url: `/merchant/invoice-info/list?merchantId=${props.merchantId}`,
      method: 'get'
    })
    if (res.code === 200) {
      invoiceList.value = res.data || []
    }
  } catch (e) {
    console.error('加载开票信息失败', e)
  } finally {
    loading.value = false
  }
}

// 新增
const handleAdd = () => {
  isEdit.value = false
  Object.assign(form, initForm())
  form.merchantId = props.merchantId
  dialogVisible.value = true
}

// 编辑
const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(form, { ...row })
  dialogVisible.value = true
}

// 设为默认
const handleSetDefault = async (row) => {
  try {
    await ElMessageBox.confirm('确定要将此开票信息设为默认吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await request({
      url: '/merchant/invoice-info/set-default',
      method: 'put',
      data: { merchantId: props.merchantId, infoId: row.id }
    })
    if (res.code === 200) {
      ElMessage.success('设置成功')
      loadList()
    } else {
      ElMessage.error(res.message || '设置失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('设置失败')
    }
  }
}

// 删除
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除此开票信息吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    const res = await request({
      url: `/merchant/invoice-info/${row.id}`,
      method: 'delete'
    })
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadList()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 提交表单
const submitForm = async () => {
  try {
    await formRef.value.validate()
    const url = isEdit.value ? '/merchant/invoice-info/update' : '/merchant/invoice-info/add'
    const res = await request({
      url,
      method: isEdit.value ? 'put' : 'post',
      data: form
    })
    if (res.code === 200) {
      ElMessage.success(isEdit.value ? '修改成功' : '新增成功')
      dialogVisible.value = false
      loadList()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (e) {
    // 表单校验失败
  }
}

// 监听 merchantId 变化
watch(() => props.merchantId, (val) => {
  if (val) {
    loadList()
  }
}, { immediate: true })
</script>

<style scoped>
.invoice-info-container {
  padding: 0;
}
.mb8 {
  margin-bottom: 8px;
}
</style>
