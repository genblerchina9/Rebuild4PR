<template>
  <div class="rent-terms">
    <!-- 区块1: 计租方式 -->
    <div class="section-title">计租方式</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="计租方式" prop="rentCalculation">
          <el-select
            v-model="formData.rentCalculation"
            :disabled="!isEditing"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option label="固定租金" value="FIXED" />
            <el-option label="扣点" value="COMMISSION" />
            <el-option label="保底取高" value="GUARANTEED_HIGHER" />
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块2: 租金标准 -->
    <div class="section-title">租金标准</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="标准租金">
          <el-input-number
            v-model="formData.standardRent"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">元/㎡/月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12" v-if="formData.rentCalculation === 'COMMISSION' || formData.rentCalculation === 'GUARANTEED_HIGHER'">
        <el-form-item label="扣点比例">
          <el-input-number
            v-model="formData.commissionRate"
            :disabled="!isEditing"
            :min="0"
            :max="100"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">%</span>
        </el-form-item>
      </el-col>
      <el-col :span="12" v-if="formData.rentCalculation === 'GUARANTEED_HIGHER'">
        <el-form-item label="保底金额">
          <el-input-number
            v-model="formData.guaranteedAmount"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">元/月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="物业费">
          <el-input-number
            v-model="formData.managementFee"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">元/㎡/月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="推广基金">
          <el-input-number
            v-model="formData.promotionFund"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">元/月</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块3: 免租与递增 -->
    <div class="section-title">免租与递增</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="装修免租期">
          <el-input-number
            v-model="formData.rentFreePeriod"
            :disabled="!isEditing"
            :min="0"
            :max="36"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="经营免租期">
          <el-input-number
            v-model="formData.operationFreePeriod"
            :disabled="!isEditing"
            :min="0"
            :max="36"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="年递增率">
          <el-input-number
            v-model="formData.annualIncreaseRate"
            :disabled="!isEditing"
            :min="0"
            :max="100"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">%</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="递增周期">
          <el-input-number
            v-model="formData.increaseCycle"
            :disabled="!isEditing"
            :min="1"
            :max="10"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">年</span>
        </el-form-item>
      </el-col>
    </el-row>

    <!-- 区块4: 保证金与付款 -->
    <div class="section-title">保证金与付款</div>
    <el-row :gutter="20">
      <el-col :span="12">
        <el-form-item label="保证金">
          <el-input-number
            v-model="formData.depositAmount"
            :disabled="!isEditing"
            :min="0"
            :precision="2"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">元</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="保证金月数">
          <el-input-number
            v-model="formData.depositMonths"
            :disabled="!isEditing"
            :min="0"
            :max="12"
            controls-position="right"
            style="width: 100%"
          />
          <span class="unit-text">月</span>
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="付款方式">
          <el-select
            v-model="formData.paymentMethod"
            :disabled="!isEditing"
            placeholder="请选择"
            style="width: 100%"
          >
            <el-option label="月付" value="MONTHLY" />
            <el-option label="季付" value="QUARTERLY" />
            <el-option label="半年付" value="SEMI_ANNUAL" />
            <el-option label="年付" value="YEARLY" />
          </el-select>
        </el-form-item>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
defineProps({
  formData: { type: Object, required: true },
  isEditing: { type: Boolean, default: false }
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
