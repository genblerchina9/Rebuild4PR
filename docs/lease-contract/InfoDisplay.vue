<template>
  <div class="info-display">
    <!-- 签约公司选择 -->
    <div class="company-section">
      <el-form-item label="签约公司">
        <el-select
          :model-value="selectedCompany"
          placeholder="请选择签约公司"
          style="width: 100%"
          size="small"
          @update:model-value="handleCompanyChange"
        >
          <el-option
            v-for="item in companyOptions"
            :key="item.ID"
            :label="item.NAME"
            :value="item.ID"
          />
        </el-select>
      </el-form-item>
    </div>

    <!-- 品牌信息 -->
    <div class="info-card">
      <div class="card-header">品牌信息</div>
      <div class="card-content">
        <div class="info-item">
          <span class="label">品牌名称：</span>
          <span class="value">{{ brandInfo.BRAND_NAME || "-" }}</span>
        </div>
        <div class="info-item">
          <span class="label">品牌代码：</span>
          <span class="value">{{ brandInfo.BRAND_CODE || "-" }}</span>
        </div>
      </div>
    </div>

    <!-- 业态信息 -->
    <div class="info-card">
      <div class="card-header">业态信息</div>
      <div class="card-content">
        <div class="info-item">
          <span class="label">业态名称：</span>
          <span class="value">{{ businessInfo.BUSINESS_NAME || "-" }}</span>
        </div>
        <div class="info-item">
          <span class="label">业态代码：</span>
          <span class="value">{{ businessInfo.BUSINESS_CODE || "-" }}</span>
        </div>
      </div>
    </div>

    <!-- 商品分类信息 -->
    <div class="info-card">
      <div class="card-header">商品分类信息</div>
      <div class="card-content">
        <div class="info-item">
          <span class="label">分类名称：</span>
          <span class="value">{{ shopInfo.CATEGORY_NAME || "-" }}</span>
        </div>
        <div class="info-item">
          <span class="label">分类代码：</span>
          <span class="value">{{ shopInfo.CATEGORY_CODE || "-" }}</span>
        </div>
      </div>
    </div>

    <!-- 铺位信息 -->
    <div class="info-card">
      <div class="card-header">铺位信息</div>
      <div class="card-content">
        <div class="info-item">
          <span class="label">铺位编号：</span>
          <span class="value">{{ storeInfo.STORE_NO || "-" }}</span>
        </div>
        <div class="info-item">
          <span class="label">铺位面积：</span>
          <span class="value">{{ storeInfo.STORE_AREA || "-" }}</span>
        </div>
      </div>
    </div>

    <!-- 商铺信息 -->
    <div class="info-card">
      <div class="card-header">商铺信息</div>
      <div class="card-content">
        <div class="info-item">
          <span class="label">商铺编号：</span>
          <span class="value">{{ shopInfo.SHOP_NO || "-" }}</span>
        </div>
        <div class="info-item">
          <span class="label">楼层位置：</span>
          <span class="value">{{ shopInfo.FLOOR_POSITION || "-" }}</span>
        </div>
      </div>
    </div>

    <!-- 商户二维码 -->
    <div v-if="showQrCode" class="info-card qrcode-card">
      <div class="card-header">
        <span>商户二维码</span>
        <el-button type="primary" link size="small" @click="toggleQrCode">
          {{ showQrCode ? "隐藏" : "显示" }}
        </el-button>
      </div>
      <div class="card-content qrcode-content">
        <div class="qrcode-placeholder">
          <div class="qr-placeholder">📱</div>
          <p>商户二维码</p>
        </div>
      </div>
    </div>

    <!-- 操作按钮 -->
    <div class="action-buttons">
      <el-button size="small" style="width: 100%" @click="toggleQrCode">
        {{ showQrCode ? "隐藏二维码" : "显示二维码" }}
      </el-button>
      <el-button size="small" style="width: 100%" @click="handleShowSalesCode">
        商铺销售码
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref } from "vue";
// 移除图标导入

const props = defineProps({
  companyOptions: {
    type: Array,
    default: () => []
  },
  brandInfo: {
    type: Object,
    default: () => ({})
  },
  businessInfo: {
    type: Object,
    default: () => ({})
  },
  shopInfo: {
    type: Object,
    default: () => ({})
  },
  storeInfo: {
    type: Object,
    default: () => ({})
  },
  taxInfo: {
    type: Object,
    default: () => ({})
  },
  companyInfo: {
    type: Object,
    default: () => ({})
  }
});

const emit = defineEmits(["company-change", "show-sales-code"]);

const selectedCompany = ref("");
const showQrCode = ref(false);

const handleCompanyChange = value => {
  selectedCompany.value = value;
  emit("company-change", value);
};

const handleShowSalesCode = () => {
  emit("show-sales-code");
};

const toggleQrCode = () => {
  showQrCode.value = !showQrCode.value;
};
</script>

<style lang="scss" scoped>
.info-display {
  display: flex;
  flex-direction: column;
  gap: 12px;
  height: 100%;
  overflow-y: auto;
  padding-right: 4px;
}

.company-section {
  padding: 12px;
  background: #fff;
  border: 1px solid #e0e0e0;
  border-radius: 4px;

  .el-form-item {
    margin-bottom: 0;

    :deep(.el-form-item__label) {
      font-size: 12px;
      font-weight: 500;
      color: #666;
    }
  }
}

.info-card {
  padding: 8px;
  background: #fff;
  border: 1px solid #4ade80;
  border-radius: 4px;
  font-size: 12px;

  &.qrcode-card {
    border-color: #60a5fa;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 4px 0 8px 0;
  font-weight: 500;
  color: #333;
  border-bottom: 1px solid #f0f0f0;
  margin-bottom: 8px;
  font-size: 13px;
}

.card-content {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;

  .label {
    color: #666;
    font-size: 11px;
    min-width: 60px;
  }

  .value {
    color: #333;
    font-size: 11px;
    font-weight: 500;
    text-align: right;
    flex: 1;
    margin-left: 8px;
  }
}

.qrcode-content {
  text-align: center;
  padding: 12px;

  .qrcode-placeholder {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    color: #999;

    .qr-placeholder {
      font-size: 48px;
      line-height: 1;
    }

    p {
      margin: 0;
      font-size: 11px;
    }
  }
}

.action-buttons {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: auto;

  .el-button {
    height: 28px;
    font-size: 11px;
  }
}

/* 滚动条样式 */
.info-display::-webkit-scrollbar {
  width: 4px;
}

.info-display::-webkit-scrollbar-track {
  background: transparent;
}

.info-display::-webkit-scrollbar-thumb {
  background-color: #ddd;
  border-radius: 2px;
}

.info-display::-webkit-scrollbar-thumb:hover {
  background-color: #bbb;
}
</style>
