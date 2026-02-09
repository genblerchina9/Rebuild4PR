<template>
  <div class="basic-info">
    <!-- 区块1: 合同基础 -->
    <div class="section-title">合同基础信息</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="合同编号">
          <el-input v-model="formData.contractNo" disabled placeholder="自动生成" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="手工合同号">
          <el-input v-model="formData.manualContractNo" :disabled="!isEditing" placeholder="请输入" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="签约部门">
          <el-input v-model="formData.deptName" :disabled="!isEditing" placeholder="请输入" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="招商人员">
          <el-input v-model="formData.signPerson" :disabled="!isEditing" placeholder="请输入" />
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块2: 商户信息 -->
    <div class="section-title">商户信息</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="商户" prop="merchantId">
          <el-select
            v-model="formData.merchantId"
            :disabled="!isEditing"
            filterable
            placeholder="请选择商户"
            style="width: 100%"
            :loading="loadingMerchants"
          >
            <el-option
              v-for="item in merchantOptions"
              :key="item.id"
              :label="item.merchantName || item.name"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="品牌">
          <el-select
            v-model="formData.brandId"
            :disabled="!isEditing"
            filterable
            clearable
            placeholder="请选择品牌"
            style="width: 100%"
            :loading="loadingBrands"
          >
            <el-option
              v-for="item in brandOptions"
              :key="item.id"
              :label="item.brandName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="签约公司">
          <el-input v-model="formData.signCompany" :disabled="!isEditing" placeholder="请输入" />
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块3: 商铺信息 -->
    <div class="section-title">商铺信息</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="铺位" prop="assetId">
          <el-select
            v-model="formData.assetId"
            :disabled="!isEditing || !!formData.intentionId"
            filterable
            placeholder="请选择铺位"
            style="width: 100%"
            :loading="loadingAssets"
          >
            <el-option
              v-for="item in assetOptions"
              :key="item.id"
              :label="item.shopName"
              :value="item.id"
            />
          </el-select>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="租赁面积">
          <el-input-number
            v-model="formData.leaseArea"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">㎡</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块4: 合同期限 -->
    <div class="section-title">合同期限</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="合同开始" prop="contractStart">
          <el-date-picker
            v-model="formData.contractStart"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="合同结束" prop="contractEnd">
          <el-date-picker
            v-model="formData.contractEnd"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="装修期开始">
          <el-date-picker
            v-model="formData.renovationStart"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="装修期结束">
          <el-date-picker
            v-model="formData.renovationEnd"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="开业日期">
          <el-date-picker
            v-model="formData.openingDate"
            :disabled="!isEditing"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="选择日期"
            style="width: 100%"
          />
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false },
  merchantOptions: { type: Array, default: () => [] },
  brandOptions: { type: Array, default: () => [] },
  assetOptions: { type: Array, default: () => [] },
  loadingMerchants: { type: Boolean, default: false },
  loadingBrands: { type: Boolean, default: false },
  loadingAssets: { type: Boolean, default: false }
})
</script>

<style scoped lang="scss">
.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  padding: 12px 0 8px;
  margin-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}
.unit-text {
  margin-left: 8px;
  color: #909399;
  font-size: 13px;
}
</style>
