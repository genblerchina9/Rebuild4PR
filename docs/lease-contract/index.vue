<template>
  <div class="main">
    <!-- 查询页面 -->
    <div v-if="!showForm" class="search-page">
      <!-- 数据模式提示 -->
      <el-alert
        v-if="appConfig.useMockData"
        title="当前使用模拟数据模式"
        type="info"
        :closable="false"
        class="mb-4"
      >
        <template #default>
          <span
            >🔄 当前使用模拟数据进行开发调试，如需切换到真实接口，请修改
            public/platform-config.json 中的 useMockData 配置</span
          >
        </template>
      </el-alert>

      <!-- 查询表单组件 -->
      <SearchForm
        :search-condition="searchCondition"
        :dept-list="deptList"
        :project-list="projectList"
        :sell-dept-list="sellDeptList"
        :show-advanced-search="showAdvancedSearch"
        :loading="loading"
        @search="handleSearch"
        @reset="handleReset"
        @toggle-advanced="toggleAdvancedSearch"
        @project-change="handleSearchProjectChange"
        @update-field="handleSearchFieldUpdate"
      />

      <!-- 数据表格组件 -->
      <DataTable
        :table-data="tableData"
        :loading="loading"
        :total="total"
        :current-page="currentPage"
        :page-size="pageSize"
        @row-click="handleRowClick"
        @view="handleView"
        @edit="handleEdit"
        @modify="handleModify"
        @renewal="handleRenewal"
        @delete="handleDelete"
        @page-change="handlePageChange"
        @size-change="handleSizeChange"
        @add="handleAdd"
        @refresh="handleSearch"
      />
    </div>

    <!-- 合同签订表单页面 -->
    <div v-else class="form-page">
      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <!-- 左侧：返回按钮 -->
            <div class="header-left">
              <el-button
                type="primary"
                :icon="useRenderIcon('ep:arrow-left')"
                @click="showForm = false"
              >
                返回列表
              </el-button>
            </div>

            <!-- 右侧：操作按钮 -->
            <div class="header-actions">
              <!-- 修改按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="edit"
                :disabled="!selectedId"
                @click="handleModifyForm"
              >
                修改
              </PermissionButton>

              <!-- 变更按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="modify"
                type="warning"
                :disabled="!selectedId || formData.STATUS >= 1"
                @click="handleModifyAction"
              >
                变更
              </PermissionButton>

              <!-- 续签按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="renewal"
                type="success"
                :disabled="!selectedId || formData.STATUS !== 3"
                @click="handleRenewalAction"
              >
                续签
              </PermissionButton>

              <!-- 删除按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="delete"
                type="danger"
                :disabled="!selectedId || formData.STATUS >= 1"
                @click="handleDeleteCurrent"
              >
                删除
              </PermissionButton>

              <!-- 复制新增按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="add"
                :disabled="!selectedId"
                style="margin-left: 20px"
                @click="handleCopyNew"
              >
                复制新增
              </PermissionButton>

              <!-- 撤销按钮：只有在编辑模式下显示 -->
              <el-button v-if="isEditing" @click="handleCancel">
                撤销
              </el-button>

              <!-- 保存按钮：只有在编辑模式下显示 -->
              <el-button v-if="isEditing" type="primary" @click="handleSave">
                保存
              </el-button>

              <!-- 审核按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="audit"
                type="success"
                :disabled="!selectedId || isEditing"
                @click="handleAudit"
              >
                审核
              </PermissionButton>

              <!-- 启动按钮：只有在查看模式下显示 -->
              <PermissionButton
                v-if="entryMode === 'view'"
                menu-path="/my-page/lease-contract"
                button-key="startup"
                type="warning"
                :disabled="!selectedId || isEditing"
                @click="handleExecute"
              >
                启动
              </PermissionButton>

              <!-- 终止按钮：只有在查看模式下显示 -->
              <el-button
                v-if="entryMode === 'view'"
                type="danger"
                :disabled="!selectedId || isEditing"
                @click="handleTerminate"
              >
                终止
              </el-button>

              <el-divider direction="vertical" />
              <span class="status-info">
                状态：<span :class="getStatusClass()">{{
                  getStatusText()
                }}</span>
              </span>
              <el-tooltip v-if="selectedId" placement="bottom" trigger="hover">
                <template #content>
                  <div class="detail-info">
                    <div>
                      <strong>录入人：</strong
                      >{{ formData.INPUT_PERSON || "-" }}
                    </div>
                    <div>
                      <strong>录入时间：</strong
                      >{{ formatDateTime(formData.INPUT_DATE) }}
                    </div>
                    <div
                      style="
                        height: 1px;
                        margin: 8px 0;
                        background: var(--el-border-color);
                      "
                    />
                    <div>
                      <strong>审核人：</strong
                      >{{ formData.AUDIT_PERSON || "-" }}
                    </div>
                    <div>
                      <strong>审核时间：</strong
                      >{{ formatDateTime(formData.AUDIT_DATE) }}
                    </div>
                    <div
                      style="
                        height: 1px;
                        margin: 8px 0;
                        background: var(--el-border-color);
                      "
                    />
                    <div>
                      <strong>启动人：</strong>{{ formData.EXEC_PERSON || "-" }}
                    </div>
                    <div>
                      <strong>启动时间：</strong
                      >{{ formatDateTime(formData.EXEC_DATE) }}
                    </div>
                    <div
                      style="
                        height: 1px;
                        margin: 8px 0;
                        background: var(--el-border-color);
                      "
                    />
                    <div>
                      <strong>终止人：</strong>{{ formData.TERM_PERSON || "-" }}
                    </div>
                    <div>
                      <strong>终止时间：</strong
                      >{{ formatDateTime(formData.TERM_DATE) }}
                    </div>
                  </div>
                </template>
                <el-icon class="info-icon"><InfoFilled /></el-icon>
              </el-tooltip>
            </div>
          </div>
        </template>

        <!-- 合同号信息卡片 -->
        <div v-if="selectedId || isEditing" class="contract-info-bar">
          <div class="contract-info-item">
            <label>合同号：</label>
            <span class="contract-number">{{ formData.CONT_NO || "-" }}</span>
          </div>
          <div class="contract-info-item">
            <label>手工合同号：</label>
            <el-input
              v-if="isEditing"
              :model-value="formData.ORI_CONT_NO"
              placeholder="请输入手工合同号"
              style="width: 200px"
              size="small"
              @update:model-value="
                val => handleFormFieldUpdate('ORI_CONT_NO', val)
              "
            />
            <span v-else class="manual-contract-number">{{
              formData.ORI_CONT_NO || "-"
            }}</span>
          </div>
        </div>

        <!-- 表单标签页 -->
        <el-tabs v-model="activeTab" class="form-tabs">
          <el-tab-pane label="基本信息" name="basic">
            <!-- 基本信息6区块布局 -->
            <BasicInfo
              :form-data="formData"
              :project-options="projectOptions"
              :dept-options="deptOptions"
              :shop-type-options="shopTypeOptions"
              :sale-caliber-options="saleCaliberOptions"
              :free-rent-periods="freeRentPeriods"
              :shop-info-list="shopInfoList"
              :is-editing="isEditing"
              :brands="brands"
              :business-types="businessTypes"
              :unit-infos="unitInfos"
              :sku-list="skuList"
              @add-period="addFreeRentPeriod"
              @remove-period="removeFreeRentPeriod"
              @update-field="handleFormFieldUpdate"
              @project-change="handleProjectChange"
              @update-periods="handleUpdatePeriods"
              @add-brand="addBrand"
              @remove-brand="removeBrand"
              @add-business="addBusiness"
              @remove-business="removeBusiness"
              @remove-unit-info="removeUnitInfo"
              @show-sales-code="handleShowSalesCode"
            />
          </el-tab-pane>

          <el-tab-pane label="结算信息" name="settlement">
            <SettlementInfo
              :time-segments="timeSegments"
              :rent-standards="rentStandards"
              :rent-decomposition="rentDecomposition"
              :service-standards="serviceStandards"
              :property-standards="propertyStandards"
              :charge-rule-list="chargeRuleList"
              :late-rules="lateRules"
              :rent-rules="rentRules"
              :form-data="formData"
              :is-editing="isEditing"
              :rate-groups="rentGroups"
              :settlement-rates="rentRates"
              :service-groups="serviceGroups"
              :service-rates="serviceRates"
              :property-groups="propertyGroups"
              :property-rates="propertyRates"
              @update-field="handleFormFieldUpdate"
              @add-time-segment="addTimeSegment"
              @delete-time-segment="deleteTimeSegment"
              @generate-time-segments="generateTimeSegments"
              @generate-rent-standard="generateRentStandard"
              @time-segment-end-date-change="handleTimeSegmentEndDateChange"
              @add-rate-group="addRateGroup"
              @delete-rate-group="deleteRateGroup"
              @add-settlement-rate="addSettlementRate"
              @delete-settlement-rate="deleteSettlementRate"
              @generate-settlement-rates="generateSettlementRates"
              @rate-group-change="onRateGroupChange"
              @decompose-rent="decomposeRent"
              @calculate-deduct-rent="calculateDeductRent"
              @toggle-clear-flag="toggleClearFlag"
              @generate-service-fee="generateServiceFee"
              @add-service-rate-group="addServiceRateGroup"
              @delete-service-rate-group="deleteServiceRateGroup"
              @add-property-rate-group="addPropertyRateGroup"
              @delete-property-rate-group="deletePropertyRateGroup"
            />
          </el-tab-pane>

          <el-tab-pane label="收费信息" name="charge">
            <ChargeInfo
              :equity-data="equityData"
              :deposit-data="depositData"
              :charge-item-data="chargeItemData"
              :payment-data="paymentData"
              :is-editing="isEditing"
              @add-equity-item="addEquityItem"
              @remove-equity-item="removeEquityItem"
              @add-deposit-item="addDepositItem"
              @remove-deposit-item="removeDepositItem"
              @add-charge-item="addChargeItem"
              @remove-charge-item="removeChargeItem"
              @add-payment-item="addPaymentItem"
              @remove-payment-item="removePaymentItem"
              @decompose-charge-items="decomposeChargeItems"
              @preview-decomposition="previewDecomposition"
            />
          </el-tab-pane>

          <el-tab-pane label="合同约定" name="agreement">
            <ContractAgreement
              :agreement-data="agreementData"
              :is-editing="isEditing"
              @update-field="handleAgreementFieldUpdate"
            />
          </el-tab-pane>

          <el-tab-pane label="附件" name="attachment">
            <Attachments
              :attachment-data="attachmentList"
              :contract-id="selectedId"
              :is-editing="isEditing"
              @add-attachment="handleAddAttachment"
              @remove-attachment="handleRemoveAttachment"
              @update-attachment="handleUpdateAttachment"
              @upload-attachment="handleUploadAttachment"
            />
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { InfoFilled } from "@element-plus/icons-vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import PermissionButton from "@/components/PermissionButton/index.vue";
import SearchForm from "./SearchForm.vue";
import DataTable from "./DataTable.vue";
import BasicInfo from "./BasicInfo.vue";
import ChargeInfo from "./ChargeInfo.vue";
import SettlementInfo from "./SettlementInfo.vue";
import ContractAgreement from "./ContractAgreement.vue";
import Attachments from "./Attachments.vue";
// InfoDisplay组件已整合到BasicInfo中
import { leaseContractApi, baseDataApi } from "./api";
import { appConfig } from "@/config/appConfig";
import { initPlatformConfig } from "@/utils/platform-config";

// 页面状态
const showForm = ref(false); // 是否显示表单页面
const activeTab = ref("basic"); // 当前活动的标签页
const isEditing = ref(false); // 是否处于编辑模式
const selectedId = ref(""); // 选中的记录ID
const originalSelectedId = ref(""); // 保存原始选中的记录ID（用于复制新增）
const entryMode = ref(""); // 进入详情页的方式：'view', 'edit', 'modify', 'renewal', 'add'
const loading = ref(false);

// 查询相关
const showAdvancedSearch = ref(false);
const searchCondition = reactive({
  CONT_NO: "",
  SUPPLIER_NAME: "",
  OU_ID_PUR: "",
  CHANNEL_ID: "",
  OU_ID_SELL: "",
  STATUS: "",
  Cont_Start1: "",
  Cont_End1: "",
  BrandID: "",
  CommoCode: "",
  Ori_Cont_No: "",
  Input_Perid: "",
  INPUT_DATE_S: "",
  INPUT_DATE_E: "",
  Audit_Perid: "",
  ACCOUNT_METH: ""
});

// 表格相关
const tableData = ref([]);
const total = ref(0);
const currentPage = ref(1);
const pageSize = ref(20);

// 表单数据
const formData = reactive({
  CONT_NO: "",
  ORI_CONT_NO: "",
  CHANNEL_ID: "",
  OU_ID_PUR: "",
  OU_ID_SELL: "",
  SUPPLIER_CODE: "",
  SUPPLIER_NAME: "",
  SIGN_COMPANY_NAME: "",
  PUR_PERN: "",
  PUR_PERN_NAME: "",
  CONT_START: "",
  CONT_END: "",
  RENOVATION_PERIOD_START: "",
  RENOVATION_PERIOD_END: "",
  OPENING_DATE: "",
  DELIVERY_DATE: "",
  OUTPUT_TAX: "",
  FREE_RENT_TYPE: "",
  SPECIAL_CONT: 0,
  LEASE_AREA: "",
  PM_AREA: "",
  SALE_CALIBER: [],
  CONT_PERN: "",
  CONT_PERN_NAME: "",
  STATUS: 0,
  STATUS_NAME: "新建",
  INPUT_PERSON: "",
  INPUT_DATE: "",
  AUDIT_PERSON: "",
  AUDIT_DATE: "",
  EXEC_PERSON: "",
  EXEC_DATE: "",
  TERM_PERSON: "",
  TERM_DATE: "",
  // 结算信息相关字段
  RENT_CHARGE_RULE: "", // 租金收费规则
  RENT_LP_RULE: "", // 租金滞纳规则
  IMF_CHARGE_RULE: "", // 服务管理费收费规则
  IMF_LP_RULE: "", // 服务管理费滞纳规则
  RENT_DECO_RULE: "", // 租金分解规则
  IMF_DECO_RULE: "" // 服务管理费分解规则
});

// 合同约定数据
const agreementData = reactive({
  penaltyRate: "",
  terminationDays: "",
  renewalPriority: "",
  sublettingRight: "",
  remark: "",
  // 合同特别约定
  specialAgreement: "",
  // 费用分摊比例字段
  creditCardRateIn: "",
  creditCardRateOut: "",
  vipCardRate: "",
  packFeeRate: "",
  trainingFee: "",
  quaFeeReturnLimit: "",
  otherRate: "",
  totalGp1: "",
  totalGp2: "",
  totalGp3: ""
});

// 各种数据数组
const freeRentPeriods = ref([]);
const shopPositions = ref([]);
const shopInfoList = ref([]); // 使用props传入的商铺信息列表
const equityData = ref([]);
const depositData = ref([]);
const chargeItemData = ref([]);
const paymentData = ref([]);

const attachmentList = ref([]);

// 结算信息相关数据
const timeSegments = ref([]);
const rentStandards = ref([]);
const serviceStandards = ref([]);
const propertyStandards = ref([]);
const chargeRuleList = ref([]); // 收费规则列表，从API加载
const lateRules = ref([]); // 滞纳金规则列表，从API加载
const rentRules = ref([]); // 租金规则列表

// 新增：扣率相关数据
const rentGroups = ref([]); // 租金扣率组
const rentRates = ref([]); // 租金扣率数据
const serviceGroups = ref([]); // 服务管理费扣率组
const serviceRates = ref([]); // 服务管理费扣率数据
const propertyGroups = ref([]); // 物业费扣率组
const propertyRates = ref([]); // 物业费扣率数据
const rentDecomposition = ref([]); // 租金分解数据
const isStepRate = ref(false); // 阶梯式标记
const isManualRentInput = ref(false); // 手工输入租金

// 选项数据
const deptList = ref([]);
const projectList = ref([]);
const sellDeptList = ref([]);
const projectOptions = ref([]);
const deptOptions = ref([]);
const shopTypeOptions = ref([]);
const saleCaliberOptions = ref([]);
const companyOptions = ref([]);

// 信息展示数据
const brandInfo = ref({});
const businessInfo = ref({});
const shopInfo = ref({});
const storeInfo = ref({});
const taxInfo = ref({});
const companyInfo = ref({});

// 配置
const uploadAction = ref("/api/upload");

// 本地数据
const brands = ref([]);
const businessTypes = ref([]);
const unitInfos = ref([]); // 铺位信息
const skuList = ref([]); // 商品销售码数据

// 查询相关方法
const handleSearch = async () => {
  // 权限检查：在获取数据前检查用户是否有查看权限
  try {
    const { hasButtonPermissionForPath } = await import(
      "@/utils/permission-helper"
    );
    const hasViewPermission = hasButtonPermissionForPath(
      "/my-page/lease-contract",
      "view"
    );

    if (!hasViewPermission) {
      ElMessage.warning({
        message: "您没有查看租赁合约数据的权限，请联系管理员申请权限",
        duration: 3000,
        showClose: true
      });
      // 清空数据
      tableData.value = [];
      total.value = 0;
      return;
    }
  } catch (error) {
    console.error("权限检查失败:", error);
  }

  loading.value = true;
  try {
    // 构建查询参数
    const params = {
      ...searchCondition,
      pageIndex: currentPage.value,
      pageSize: pageSize.value
    };

    // 调用API服务
    const response = await leaseContractApi.getContractList(params);

    if (response.code === 200) {
      tableData.value = response.data.list || [];
      total.value = response.data.total || 0;

      if (appConfig.useMockData) {
        ElMessage.success(
          `查询成功，共找到 ${response.data.total} 条记录（模拟数据）`
        );
      } else {
        ElMessage.success(`查询成功，共找到 ${response.data.total} 条记录`);
      }
    } else {
      ElMessage.error(response.message || "查询失败");
      tableData.value = [];
      total.value = 0;
    }
  } catch (error) {
    console.error("查询失败:", error);
    ElMessage.error("查询失败：" + (error.message || "网络错误"));
  } finally {
    loading.value = false;
  }
};

const handleReset = () => {
  Object.keys(searchCondition).forEach(key => {
    searchCondition[key] = "";
  });
};

const toggleAdvancedSearch = () => {
  showAdvancedSearch.value = !showAdvancedSearch.value;
};

const handleSearchProjectChange = value => {
  console.log("项目变化:", value);
};

const handleSearchFieldUpdate = (field, value) => {
  searchCondition[field] = value;
};

// 工具栏方法
const handleAdd = () => {
  resetFormData();
  showForm.value = true;
  activeTab.value = "basic";
  isEditing.value = true;
  selectedId.value = null;
  entryMode.value = "add"; // 设置为新增模式
};

const handleModifyForm = () => {
  isEditing.value = true;
  entryMode.value = "edit"; // 切换到编辑模式
};

const handleDeleteCurrent = () => {
  if (!selectedId.value) return;

  ElMessageBox.confirm("确定要删除当前记录吗？", "确认删除", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(() => {
    ElMessage.success("删除成功");
    showForm.value = false;
  });
};

const handleCancel = () => {
  isEditing.value = false;
  entryMode.value = "view"; // 返回查看模式

  // 如果是复制新增模式（有保存的原始selectedId），恢复到原来选中的记录
  if (originalSelectedId.value && !selectedId.value) {
    selectedId.value = originalSelectedId.value;
    const foundRecord = tableData.value.find(
      record => record.CONT_NO === originalSelectedId.value
    );
    if (foundRecord) {
      handleView(foundRecord); // 重新加载原记录数据
    }
    originalSelectedId.value = null; // 清空保存的原始ID
  } else if (selectedId.value) {
    // 如果有selectedId，重新加载该记录的数据
    const foundRecord = tableData.value.find(
      record => record.CONT_NO === selectedId.value
    );
    if (foundRecord) {
      handleView(foundRecord);
    }
  }
};

const handleCopyNew = async () => {
  if (!selectedId.value) return;

  try {
    loading.value = true;

    // 获取当前选中合同的详情
    const response = await leaseContractApi.getContractDetail(selectedId.value);

    if (response.code === 200) {
      const data = response.data;

      // 如果有项目ID，先加载对应的部门数据
      if (data.CHANNEL_ID) {
        await handleProjectChange(data.CHANNEL_ID);
        await new Promise(resolve => setTimeout(resolve, 100));
      }

      // 格式化日期字段
      if (data.CONT_START) {
        data.CONT_START = data.CONT_START.split(" ")[0];
      }
      if (data.CONT_END) {
        data.CONT_END = data.CONT_END.split(" ")[0];
      }
      if (data.RENOVATION_PERIOD_START) {
        data.RENOVATION_PERIOD_START =
          data.RENOVATION_PERIOD_START.split(" ")[0];
      }
      if (data.RENOVATION_PERIOD_END) {
        data.RENOVATION_PERIOD_END = data.RENOVATION_PERIOD_END.split(" ")[0];
      }
      if (data.OPENING_DATE) {
        data.OPENING_DATE = data.OPENING_DATE.split(" ")[0];
      }
      if (data.DELIVERY_DATE) {
        data.DELIVERY_DATE = data.DELIVERY_DATE.split(" ")[0];
      }

      // 确保部门ID为字符串类型
      if (data.OU_ID_PUR !== undefined && data.OU_ID_PUR !== null) {
        data.OU_ID_PUR = String(data.OU_ID_PUR);
      }
      if (data.OU_ID_SELL !== undefined && data.OU_ID_SELL !== null) {
        data.OU_ID_SELL = String(data.OU_ID_SELL);
      }

      // 处理招商人员名称
      if (data.PUR_PERN && data.PUR_PERN !== "0" && data.PUR_PERN !== "") {
        try {
          const personResponse = await baseDataApi.getPersonById(data.PUR_PERN);
          if (personResponse.code === 200 && personResponse.data) {
            data.PUR_PERN_NAME = personResponse.data.NAME;
          }
        } catch (error) {
          console.error("获取招商人员信息失败:", error);
        }
      }

      // 复制数据但清空关键字段以创建新记录
      const copyData = {
        ...data,
        CONT_NO: "", // 清空合同号，让系统生成新的
        ORI_CONT_NO: "", // 清空手工合同号
        STATUS: 0, // 重置状态为新建
        STATUS_NAME: "新建",
        INPUT_PERSON: "", // 清空录入信息
        INPUT_DATE: "",
        AUDIT_PERSON: "", // 清空审核信息
        AUDIT_DATE: "",
        EXEC_PERSON: "", // 清空启动信息
        EXEC_DATE: "",
        TERM_PERSON: "", // 清空终止信息
        TERM_DATE: ""
      };

      // 加载复制的数据
      loadFormData(copyData);

      // 加载相关信息
      await loadRelatedInfo(copyData);

      // 设置为编辑模式
      showForm.value = true;
      activeTab.value = "basic";
      isEditing.value = true;
      entryMode.value = "add"; // 设置为新增模式
      originalSelectedId.value = selectedId.value; // 保存原始selectedId
      selectedId.value = null; // 清空选中ID，表示这是新记录

      ElMessage.success("已复制合同数据，请修改相关信息后保存");
    } else {
      ElMessage.error(response.message || "获取合同详情失败");
    }
  } catch (error) {
    console.error("复制新增失败:", error);
    ElMessage.error("复制新增失败");
  } finally {
    loading.value = false;
  }
};

const handleSave = () => {
  ElMessage.success("保存成功");
  isEditing.value = false;
  entryMode.value = "view"; // 保存后切换到查看模式
  originalSelectedId.value = null; // 清空保存的原始ID
};

const handleAudit = () => {
  ElMessage.success("审核成功");
};

const handleExecute = () => {
  ElMessage.success("启动成功");
};

const handleTerminate = () => {
  ElMessage.success("终止成功");
};

// 表格操作方法
const handleRowClick = row => {
  console.log("行点击:", row);
};

const handleView = async row => {
  // 权限检查：在获取详细信息前检查用户是否有查看权限
  try {
    const { hasButtonPermissionForPath } = await import(
      "@/utils/permission-helper"
    );
    const hasViewPermission = hasButtonPermissionForPath(
      "/my-page/lease-contract",
      "view"
    );

    if (!hasViewPermission) {
      ElMessage.warning({
        message: "您没有查看详细信息的权限，请联系管理员申请权限",
        duration: 3000,
        showClose: true
      });
      return;
    }
  } catch (error) {
    console.error("权限检查失败:", error);
  }

  try {
    loading.value = true;

    // 获取合同详情
    const response = await leaseContractApi.getContractDetail(row.CONT_NO);

    if (response.code === 200) {
      const data = response.data;

      // 如果有项目ID，先加载对应的部门数据，等待完成后再设置数据
      if (data.CHANNEL_ID) {
        await handleProjectChange(data.CHANNEL_ID);

        // 给一个短暂的延迟确保数据加载完成
        await new Promise(resolve => setTimeout(resolve, 100));
      }

      // 格式化日期字段，移除时间部分
      if (data.CONT_START) {
        data.CONT_START = data.CONT_START.split(" ")[0];
      }
      if (data.CONT_END) {
        data.CONT_END = data.CONT_END.split(" ")[0];
      }

      // 确保部门ID为字符串类型，与下拉列表匹配
      if (data.OU_ID_PUR !== undefined && data.OU_ID_PUR !== null) {
        data.OU_ID_PUR = String(data.OU_ID_PUR);
      }
      if (data.OU_ID_SELL !== undefined && data.OU_ID_SELL !== null) {
        data.OU_ID_SELL = String(data.OU_ID_SELL);
      }

      // 检查部门是否在列表中，如果不在则触发重新加载
      if (data.OU_ID_PUR && deptList.value.length > 0) {
        const foundDept = deptList.value.find(
          dept => dept.ID === data.OU_ID_PUR
        );
        if (!foundDept && data.CHANNEL_ID) {
          await handleProjectChange(data.CHANNEL_ID);
          // 再次设置部门ID
          if (data.OU_ID_PUR !== undefined && data.OU_ID_PUR !== null) {
            data.OU_ID_PUR = String(data.OU_ID_PUR);
          }
          if (data.OU_ID_SELL !== undefined && data.OU_ID_SELL !== null) {
            data.OU_ID_SELL = String(data.OU_ID_SELL);
          }
        }
      }

      // 处理招商人员名称显示
      if (data.PUR_PERN && data.PUR_PERN !== "0" && data.PUR_PERN !== "") {
        // 招商人员ID存在，通过API获取名称
        try {
          const personResponse = await baseDataApi.getPersonById(data.PUR_PERN);
          if (personResponse.code === 200 && personResponse.data) {
            data.PUR_PERN_NAME = personResponse.data.NAME;
            console.log(
              `✅ 招商人员信息获取成功: ID=${data.PUR_PERN}, Name=${data.PUR_PERN_NAME}`
            );

            // 异步更新formData中的招商人员姓名
            formData.PUR_PERN_NAME = personResponse.data.NAME;
          } else {
            console.log(`⚠️ 招商人员API查询无结果: ID=${data.PUR_PERN}`);
          }
        } catch (error) {
          console.error("获取招商人员信息失败:", error);
        }
      }

      loadFormData(data);
      showForm.value = true;
      activeTab.value = "basic";
      isEditing.value = false;
      selectedId.value = row.CONT_NO;
      entryMode.value = "view"; // 设置为查看模式

      // 加载相关信息
      await loadRelatedInfo(data);
    } else {
      ElMessage.error(response.message || "获取合同详情失败");
    }
  } catch (error) {
    console.error("获取合同详情失败:", error);
    ElMessage.error("获取合同详情失败");
  } finally {
    loading.value = false;
  }
};

const handleEdit = row => {
  loadFormData(row);
  showForm.value = true;
  activeTab.value = "basic";
  isEditing.value = true;
  selectedId.value = row.CONT_NO;
  entryMode.value = "edit"; // 设置为编辑模式
};

// 表格中的变更操作
const handleModify = row => {
  ElMessage.info(`变更合同: ${row.CONT_NO}`);
};

const handleDelete = row => {
  ElMessage.success("删除成功");
};

const handlePageChange = page => {
  currentPage.value = page;
  handleSearch();
};

const handleSizeChange = size => {
  pageSize.value = size;
  currentPage.value = 1;
  handleSearch();
};

// 免租期间管理
const addFreeRentPeriod = () => {
  freeRentPeriods.value.push({
    startDate: "",
    endDate: ""
  });
};

const removeFreeRentPeriod = index => {
  freeRentPeriods.value.splice(index, 1);
};

// 收费信息管理
const addEquityItem = () => {
  equityData.value.push({
    equityType: null,
    dealType: "0",
    minDiscount: "",
    maxDiscount: "",
    shareRatio: ""
  });
};

const removeEquityItem = index => {
  equityData.value.splice(index, 1);
};

const addDepositItem = () => {
  depositData.value.push({
    depositItem: null,
    depositItemName: "",
    chargeMethod: "1",
    chargeAmount: "",
    returnTime: ""
  });
};

const removeDepositItem = index => {
  depositData.value.splice(index, 1);
};

const addChargeItem = () => {
  chargeItemData.value.push({
    chargeItem: "",
    startDate: "",
    endDate: "",
    chargeMethod: "",
    chargeType: "",
    unitPrice: "",
    chargeAmount: "",
    chargeRule: "",
    lateRule: "",
    deductionRate: "",
    deductionLimit: ""
  });
};

const removeChargeItem = index => {
  chargeItemData.value.splice(index, 1);
};

const decomposeChargeItems = () => {
  if (!selectedId.value) {
    ElMessage.warning("请先选择合同记录");
    return;
  }

  ElMessage.info("正在分解收费项目...");

  // 调用分解收费项目接口
  leaseContractApi
    .decomposeChargeItems(selectedId.value, currentData.value)
    .then(response => {
      if (response.Success) {
        ElMessage.success("收费项目分解成功");
        // 重新获取数据
        loadContractDetail(selectedId.value);
      } else {
        ElMessage.error("收费项目分解失败: " + response.ErrorMessage);
      }
    })
    .catch(error => {
      console.error("分解收费项目失败:", error);
      ElMessage.error("分解收费项目操作失败");
    });
};

const previewDecomposition = row => {
  console.log("预览分解:", row);
  ElMessage.info("预览分解功能正在开发中...");
};

const addPaymentItem = () => {
  paymentData.value.push({
    chargeAllocType: null,
    chargeItem: "",
    chargeMethod: "1",
    lateRule: "1",
    apportionPct: ""
  });
};

const removePaymentItem = index => {
  paymentData.value.splice(index, 1);
};

// 附件管理
// 附件处理方法
const handleAddAttachment = attachment => {
  console.log("🆕 主页面接收到添加附件请求:", {
    新附件数据: attachment,
    当前附件列表长度: attachmentList.value.length
  });
  // 确保附件有所有必需的字段
  const newAttachment = {
    ...attachment,
    annexName: attachment.annexName || "", // 附件名称（下拉选择）
    annexDate: attachment.annexDate || "", // 附件日期（手动设置）
    fileName: attachment.fileName || "", // 实际文件名
    filePath: attachment.filePath || "", // 文件路径
    fileSize: attachment.fileSize || 0, // 文件大小
    uploader: attachment.uploader || "当前用户"
  };
  attachmentList.value.push(newAttachment);
  console.log("✅ 附件添加完成，新的列表长度:", attachmentList.value.length);
};

const handleRemoveAttachment = index => {
  attachmentList.value.splice(index, 1);
};

const handleUpdateAttachment = (index, field, value) => {
  console.log("🔄 主页面处理附件更新:", {
    索引: index,
    字段: field,
    值: value,
    当前附件列表长度: attachmentList.value.length,
    目标附件: attachmentList.value[index]
  });

  if (attachmentList.value[index]) {
    attachmentList.value[index][field] = value;
    console.log("✅ 附件字段更新成功:", {
      更新后的附件: attachmentList.value[index],
      整个附件列表: attachmentList.value
    });
  } else {
    console.error("❌ 附件索引越界:", {
      索引: index,
      附件列表长度: attachmentList.value.length
    });
  }
};

const handleUploadAttachment = uploadData => {
  const { index, filePath, fileName, fileSize } = uploadData;
  if (attachmentList.value[index]) {
    attachmentList.value[index].filePath = filePath;
    attachmentList.value[index].fileName = fileName;
    attachmentList.value[index].fileSize = fileSize;
    attachmentList.value[index].uploadDate = new Date().toISOString();
  }
};

// 信息展示相关
const handleCompanyChange = value => {
  console.log("签约公司变化:", value);
};

const handleShowSalesCode = () => {
  // 这个方法由BasicInfo组件处理，主组件只需要传递数据
  console.log("商品销售码对话框已在BasicInfo组件中处理");
};

// 表单字段更新处理
const handleFormFieldUpdate = (field, value) => {
  formData[field] = value;
};

const handleAgreementFieldUpdate = (field, value) => {
  agreementData[field] = value;
};

const handleProjectChange = async value => {
  if (!value) {
    deptList.value = [];
    sellDeptList.value = [];
    return;
  }

  // 项目变化时重新加载部门数据
  await loadDeptDataByProject(value);

  // 只在项目变更时清空之前选择的部门（不在查看详情时清空）
  if (!selectedId.value) {
    formData.OU_ID_PUR = "";
    formData.OU_ID_SELL = "";
  }

  // 重新加载签约公司列表（根据项目过滤）
  if (value) {
    try {
      const companyResponse = await baseDataApi.getCompanyListByProject(value);
      if (companyResponse.code === 200) {
        companyOptions.value = companyResponse.data || [];
        console.log("签约公司列表加载成功:", companyOptions.value.length);
      }
    } catch (err) {
      console.log("获取签约公司列表失败", err);
    }
  }
};

// 根据项目ID加载部门数据
const loadDeptDataByProject = async projectId => {
  try {
    console.log("开始加载项目部门数据，项目ID:", projectId);

    // 尝试并行加载部门和销售部门
    const [deptRes, sellDeptRes] = await Promise.all([
      baseDataApi.getDeptListByProject(projectId).catch(err => {
        console.error("项目部门API调用失败:", err);
        console.log("错误详情:", err.message);
        return { code: 500, data: [], message: "加载失败" };
      }),
      baseDataApi.getSellDeptListByProject(projectId).catch(err => {
        console.error("销售部门API调用失败:", err);
        console.log("错误详情:", err.message);
        return { code: 500, data: [], message: "加载失败" };
      })
    ]);

    if (deptRes.code === 200) {
      deptList.value = deptRes.data || [];
      deptOptions.value = deptRes.data || [];
      console.log("部门数据加载成功:", deptList.value.length, "条记录");
    } else {
      // 如果项目特定部门加载失败，使用已加载的全局部门列表
      if (deptList.value.length === 0) {
        console.log("使用全局部门列表作为备选方案");
        // 保持现有的全局部门列表不变
      }
    }

    if (sellDeptRes.code === 200) {
      sellDeptList.value = sellDeptRes.data || [];
      console.log("销售部门数据加载成功:", sellDeptList.value.length, "条记录");
    } else {
      // 如果销售部门加载失败，使用全局部门列表作为备选
      if (sellDeptList.value.length === 0 && deptList.value.length > 0) {
        sellDeptList.value = [...deptList.value];
        console.log("使用全局部门列表作为销售部门备选方案");
      }
    }
  } catch (error) {
    console.error("加载部门数据失败:", error);
    console.log("使用现有部门列表继续操作");
    // 不清空现有列表，保持原有数据
    // 不显示错误消息，因为这只是增强功能
  }
};

const handleUpdatePeriods = periods => {
  freeRentPeriods.value = periods;
};

// 结算信息相关方法
const addTimeSegment = () => {
  timeSegments.value.push({
    INX: timeSegments.value.length + 1,
    START_DATE: "",
    END_DATE: ""
  });
};

const deleteTimeSegment = index => {
  timeSegments.value.splice(index, 1);
  // 重新排序
  timeSegments.value.forEach((item, idx) => {
    item.INX = idx + 1;
  });
};

const generateTimeSegments = () => {
  if (!formData.CONT_START || !formData.CONT_END) {
    ElMessage.warning("请先设置合同开始和结束日期");
    return;
  }

  const startDate = new Date(formData.CONT_START);
  const endDate = new Date(formData.CONT_END);
  const segments = [];

  let currentDate = new Date(startDate);
  let index = 1;

  while (currentDate < endDate) {
    const segmentEnd = new Date(
      currentDate.getFullYear() + 1,
      currentDate.getMonth(),
      currentDate.getDate() - 1
    );
    if (segmentEnd > endDate) {
      segmentEnd.setTime(endDate.getTime());
    }

    segments.push({
      INX: index++,
      START_DATE: currentDate.toISOString().split("T")[0],
      END_DATE: segmentEnd.toISOString().split("T")[0]
    });

    currentDate = new Date(
      currentDate.getFullYear() + 1,
      currentDate.getMonth(),
      currentDate.getDate()
    );
  }

  timeSegments.value = segments;
  ElMessage.success(`已生成 ${segments.length} 个时间段`);
};

const generateRentStandard = () => {
  if (timeSegments.value.length === 0) {
    ElMessage.warning("请先生成时间段");
    return;
  }

  const standards = timeSegments.value.map(segment => ({
    INX: segment.INX,
    START_DATE: segment.START_DATE,
    END_DATE: segment.END_DATE,
    RENT_PAYMENT: 1, // 默认月租金
    RULE_CODE: "", // 租金规则
    RENTAL_UNIT_PRICE: 0,
    DAILY_RENT: 0, // 租金
    ANNUAL_RENT: 0, // 总租金
    SUM_DEDUCT_RENT: 0 // 减免后总租金
  }));

  rentStandards.value = standards;

  // 同时生成服务费和物业费标准
  serviceStandards.value = timeSegments.value.map(segment => ({
    INX: segment.INX,
    START_DATE: segment.START_DATE,
    END_DATE: segment.END_DATE,
    IMF_UNIT_PRICE: 0,
    IMF_AREA: formData.LEASE_AREA || 0,
    IMF_AMOUNT: 0
  }));

  propertyStandards.value = timeSegments.value.map(segment => ({
    INX: segment.INX,
    START_DATE: segment.START_DATE,
    END_DATE: segment.END_DATE,
    PROPERTY_UNIT_PRICE: 0,
    PROPERTY_AREA: formData.LEASE_AREA || 0,
    PROPERTY_AMOUNT: 0
  }));

  ElMessage.success("已生成租金标准");
};

const handleTimeSegmentEndDateChange = index => {
  // 处理时间段结束日期变更
  console.log("时间段结束日期变更:", index);
};

// 状态相关方法
const getStatusClass = () => {
  const statusTypeMap = {
    0: "status-new",
    1: "status-pending",
    2: "status-active",
    3: "status-normal",
    4: "status-expired",
    5: "status-terminated"
  };
  return statusTypeMap[formData.STATUS] || "status-new";
};

const getStatusText = () => {
  const statusMap = {
    0: "未审核",
    1: "待启动",
    2: "试销",
    3: "正常",
    4: "到期",
    5: "终止",
    6: "清退",
    7: "审批中"
  };
  return statusMap[formData.STATUS] || "未审核";
};

// 工具方法
const resetFormData = () => {
  Object.keys(formData).forEach(key => {
    if (key === "STATUS") {
      formData[key] = 0;
    } else if (key === "STATUS_NAME") {
      formData[key] = "新建";
    } else {
      formData[key] = "";
    }
  });
  Object.keys(agreementData).forEach(key => {
    agreementData[key] = "";
  });
  freeRentPeriods.value = [];
  shopInfoList.value = []; // 新建时不初始化商铺信息记录，只有选择铺位或手动新增时才添加
  equityData.value = [];
  depositData.value = [];
  chargeItemData.value = [];
  paymentData.value = [];

  attachmentList.value = [];

  // 清除结算信息相关数据
  timeSegments.value = [];
  rentStandards.value = [];
  serviceStandards.value = [];
  propertyStandards.value = [];
  rentGroups.value = [];
  rentRates.value = [];
  serviceGroups.value = [];
  serviceRates.value = [];
  propertyGroups.value = [];
  propertyRates.value = [];
  rentDecomposition.value = [];

  // 清除品牌和业态数据
  brands.value = [];
  businessTypes.value = [];
  unitInfos.value = [];
  skuList.value = [];
};

const loadFormData = data => {
  Object.keys(formData).forEach(key => {
    if (data[key] !== undefined) {
      formData[key] = data[key];
    }
  });

  // 确保下拉选择字段为字符串类型，以匹配select组件的选项值
  if (data.FREE_RENT_TYPE !== undefined && data.FREE_RENT_TYPE !== null) {
    formData.FREE_RENT_TYPE = String(data.FREE_RENT_TYPE);
  }
  if (data.SHOP_TYPE !== undefined && data.SHOP_TYPE !== null) {
    formData.SHOP_TYPE = String(data.SHOP_TYPE);
  }
  if (data.SALE_CALIBER !== undefined && data.SALE_CALIBER !== null) {
    formData.SALE_CALIBER = String(data.SALE_CALIBER);
  }

  // 特别处理收费规则相关字段，确保它们正确映射到formData
  console.log("🔧 处理收费规则字段映射:", {
    原始数据: {
      RENT_CHARGE_RULE: data.RENT_CHARGE_RULE,
      RENT_LP_RULE: data.RENT_LP_RULE,
      IMF_CHARGE_RULE: data.IMF_CHARGE_RULE,
      IMF_LP_RULE: data.IMF_LP_RULE,
      RENT_DECO_RULE: data.RENT_DECO_RULE,
      IMF_DECO_RULE: data.IMF_DECO_RULE
    }
  });

  // 显式处理收费规则字段
  if (data.RENT_CHARGE_RULE !== undefined)
    formData.RENT_CHARGE_RULE = data.RENT_CHARGE_RULE;
  if (data.RENT_LP_RULE !== undefined)
    formData.RENT_LP_RULE = data.RENT_LP_RULE;
  if (data.IMF_CHARGE_RULE !== undefined)
    formData.IMF_CHARGE_RULE = data.IMF_CHARGE_RULE;
  if (data.IMF_LP_RULE !== undefined) formData.IMF_LP_RULE = data.IMF_LP_RULE;
  if (data.RENT_DECO_RULE !== undefined)
    formData.RENT_DECO_RULE = data.RENT_DECO_RULE;
  if (data.IMF_DECO_RULE !== undefined)
    formData.IMF_DECO_RULE = data.IMF_DECO_RULE;

  // 加载基本信息相关子表数据
  if (data.shopInfoList && data.shopInfoList.length > 0) {
    shopInfoList.value = data.shopInfoList;
  } else {
    shopInfoList.value = []; // 如果没有商铺信息数据，保持空数组
  }

  // 加载收费信息相关数据
  if (data.equityData) equityData.value = data.equityData;
  if (data.depositData) depositData.value = data.depositData;
  if (data.chargeItemData) chargeItemData.value = data.chargeItemData;
  if (data.paymentData) paymentData.value = data.paymentData;

  // 加载其他数据
  if (data.freeRentPeriods) freeRentPeriods.value = data.freeRentPeriods;

  // 加载附件数据 - 兼容老系统字段结构
  if (data.attachments) {
    attachmentList.value = data.attachments.map(attachment => ({
      ...attachment,
      // 兼容老系统字段名
      annexName: attachment.annexName || attachment.ANNEX_NAME || "",
      annexDate: attachment.annexDate || attachment.ANNEX_DATE || "",
      fileName: attachment.fileName || attachment.ANNEX_FILENAME || "",
      filePath: attachment.filePath || attachment.ANNEX_FILEPATH || "",
      fileSize: attachment.fileSize || 0,
      uploader: attachment.uploader || "系统"
    }));
  } else if (data.LCont_Annex) {
    // 如果是老系统的LCont_Annex格式
    attachmentList.value = data.LCont_Annex.map(attachment => ({
      id: attachment.INX || Date.now(),
      annexName: attachment.ANNEX_NAME || "",
      annexDate: attachment.ANNEX_DATE || "",
      fileName: attachment.ANNEX_FILENAME || "",
      filePath: attachment.ANNEX_FILEPATH || "",
      fileSize: attachment.fileSize || 0,
      uploader: attachment.uploader || "系统"
    }));
  }

  // 加载合同约定数据
  if (data.agreementData) {
    Object.keys(agreementData).forEach(key => {
      if (data.agreementData[key] !== undefined) {
        agreementData[key] = data.agreementData[key];
      }
    });
  }

  // 加载结算信息相关数据
  if (data.timeSegments) timeSegments.value = data.timeSegments;
  if (data.rentStandards) rentStandards.value = data.rentStandards;
  if (data.serviceStandards) serviceStandards.value = data.serviceStandards;
  if (data.propertyStandards) propertyStandards.value = data.propertyStandards;
  if (data.rentGroups) rentGroups.value = data.rentGroups;
  if (data.rentRates) rentRates.value = data.rentRates;
  if (data.serviceGroups) serviceGroups.value = data.serviceGroups;
  if (data.serviceRates) serviceRates.value = data.serviceRates;
  if (data.propertyGroups) propertyGroups.value = data.propertyGroups;
  if (data.propertyRates) propertyRates.value = data.propertyRates;
  if (data.rentDecomposition) rentDecomposition.value = data.rentDecomposition;

  // 加载品牌和业态信息
  if (data.brandInfos) brands.value = data.brandInfos;
  if (data.formatInfos) businessTypes.value = data.formatInfos;

  // 加载铺位信息到BasicInfo组件（铺位信息在BasicInfo中处理）
  if (data.unitInfos) {
    // 将铺位信息传递给BasicInfo组件使用
    // BasicInfo组件内部会处理铺位数据的显示
    unitInfos.value = data.unitInfos;
  }

  // 加载商品销售码数据
  if (data.skuList) skuList.value = data.skuList;

  // 打印加载的数据用于调试
  console.log("📊 合同数据加载完成:", {
    基本信息: {
      合同号: data.CONT_NO,
      商户: data.SUPPLIER_NAME,
      签约公司: data.COMPANY_NAME,
      招商人员: data.PUR_PERN_NAME,
      合同员: data.CONT_PERN_NAME,
      商铺类型: data.SHOP_TYPE,
      租赁面积: data.LEASE_AREA,
      物业面积: data.PM_AREA,
      商铺信息: data.shopInfoList?.length || 0
    },
    部门信息: {
      签订部门ID: data.OU_ID_PUR,
      销售部门ID: data.OU_ID_SELL,
      部门列表长度: deptList.value.length,
      找到的部门: deptList.value.find(d => d.ID === data.OU_ID_PUR)?.NAME
    },
    结算信息: {
      时间段: data.timeSegments?.length || 0,
      租金标准: data.rentStandards?.length || 0,
      扣率组: data.rentGroups?.length || 0,
      扣率数据: data.rentRates?.length || 0,
      租金分解: data.rentDecomposition?.length || 0,
      服务费标准: data.serviceStandards?.length || 0,
      物业费标准: data.propertyStandards?.length || 0
    },
    收费信息: {
      权益物: data.equityData?.length || 0,
      保证金: data.depositData?.length || 0,
      收费项目: data.chargeItemData?.length || 0,
      支付方式: data.paymentData?.length || 0
    },
    其他信息: {
      免租期间: data.freeRentPeriods?.length || 0,

      附件: data.attachments?.length || 0,
      品牌数量: data.brandInfos?.length || 0,
      业态数量: data.formatInfos?.length || 0,
      铺位数量: data.unitInfos?.length || 0,
      商品销售码: data.skuList?.length || 0
    }
  });

  // 专门调试API原始数据字段
  console.log("🔍 直接使用API原始字段:", {
    SUPPLIER_NAME: data.SUPPLIER_NAME,
    SIGN_COMPANY_NAME: data.SIGN_COMPANY_NAME,
    PUR_PERN: data.PUR_PERN,
    PUR_PERN_NAME: data.PUR_PERN_NAME,
    INPUT_PERN: data.INPUT_PERN,
    OU_NAME: data.OU_NAME,
    OU_ID_PUR: data.OU_ID_PUR,
    SHOP_TYPE: data.SHOP_TYPE,
    LEASE_AREA: data.LEASE_AREA,
    PM_AREA: data.PM_AREA,
    OUTPUT_TAX: data.OUTPUT_TAX
  });

  // 调试formData的实际内容
  console.log("📋 formData实际内容:", {
    全部字段: Object.keys(formData),
    关键字段值: {
      SUPPLIER_NAME: formData.SUPPLIER_NAME,
      SIGN_COMPANY_NAME: formData.SIGN_COMPANY_NAME,
      PUR_PERN: formData.PUR_PERN,
      PUR_PERN_NAME: formData.PUR_PERN_NAME,
      INPUT_PERN: formData.INPUT_PERN,
      LEASE_AREA: formData.LEASE_AREA,
      PM_AREA: formData.PM_AREA
    }
  });
};

// 加载相关信息
const loadRelatedInfo = async data => {
  try {
    // 并行加载相关信息
    const promises = [];

    if (data.BrandID) {
      promises.push(baseDataApi.getBrandInfo(data.BrandID));
    }
    if (data.BUSINESS_TYPE) {
      promises.push(baseDataApi.getBusinessInfo(data.BUSINESS_TYPE));
    }
    if (data.CATEGORY_ID) {
      promises.push(baseDataApi.getCategoryInfo(data.CATEGORY_ID));
    }
    if (data.SHOP_ID) {
      promises.push(baseDataApi.getShopInfo(data.SHOP_ID));
    }
    if (data.STORE_ID) {
      promises.push(baseDataApi.getStoreInfo(data.STORE_ID));
    }

    const results = await Promise.all(promises);

    // 设置相关信息
    results.forEach((result, index) => {
      if (result.code === 200) {
        switch (index) {
          case 0:
            brandInfo.value = result.data;
            break;
          case 1:
            businessInfo.value = result.data;
            break;
          case 2:
            // 商品分类信息
            break;
          case 3:
            shopInfo.value = result.data;
            break;
          case 4:
            storeInfo.value = result.data;
            break;
        }
      }
    });
  } catch (error) {
    console.error("加载相关信息失败:", error);
  }
};

const handleRenewal = async row => {
  // 权限检查：在执行续签前检查用户是否有续签权限
  try {
    const { hasButtonPermissionForPath } = await import(
      "@/utils/permission-helper"
    );
    const hasRenewalPermission = hasButtonPermissionForPath(
      "/my-page/lease-contract",
      "renewal"
    );

    if (!hasRenewalPermission) {
      ElMessage.warning({
        message: "您没有续签合同的权限，请联系管理员申请权限",
        duration: 3000,
        showClose: true
      });
      return;
    }
  } catch (error) {
    console.error("权限检查失败:", error);
  }

  try {
    await ElMessageBox.confirm(
      `确定要续签合同号为 ${row.CONT_NO} 的合同吗？`,
      "续签确认",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }
    );

    ElMessage.success(`合同 ${row.CONT_NO} 续签申请已提交`);
    // 这里可以添加实际的续签逻辑
  } catch (error) {
    if (error !== "cancel") {
      console.error("续签操作失败:", error);
      ElMessage.error("续签操作失败");
    }
  }
};

// 格式化日期时间
const formatDateTime = dateTime => {
  if (!dateTime) return "-";
  return new Date(dateTime).toLocaleString("zh-CN");
};

// 初始化数据 - 参考老项目的容错处理方式
const initializeData = async () => {
  console.log("🔄 开始初始化数据...");

  // 逐个加载基础数据，避免一个失败影响全部
  await loadDeptList();
  await loadProjectList();
  await loadSellDeptList();
  await loadShopTypeList();
  await loadSaleCaliberList();
  await loadCompanyList();
  await loadRentRules();
  await loadChargeRules();
  await loadLateRules();

  console.log("📊 基础数据加载完成:", {
    部门数量: deptList.value.length,
    项目数量: projectList.value.length,
    销售部门数量: sellDeptList.value.length,
    商铺类型数量: shopTypeOptions.value.length,
    销售口径数量: saleCaliberOptions.value.length,
    签约公司数量: companyOptions.value.length,
    租金规则数量: rentRules.value.length,
    收费规则数量: chargeRuleList.value.length,
    滞纳金规则数量: lateRules.value.length
  });
};

// 加载部门列表
const loadDeptList = async () => {
  try {
    const deptRes = await baseDataApi.getDeptList();
    if (deptRes.code === 200) {
      deptList.value = deptRes.data || [];
      deptOptions.value = deptRes.data || [];
    } else {
      console.warn("⚠️ 部门数据加载失败:", deptRes.message);
      deptList.value = [];
      deptOptions.value = [];
    }
  } catch (error) {
    console.error("❌ 部门数据加载异常:", error);
    ElMessage.warning("部门数据加载失败，将继续加载其他数据");
    deptList.value = [];
    deptOptions.value = [];
  }
};

// 加载项目列表
const loadProjectList = async () => {
  try {
    const projectRes = await baseDataApi.getProjectList();
    if (projectRes.code === 200) {
      projectList.value = projectRes.data || [];
      projectOptions.value = projectRes.data || [];
    } else {
      console.warn("⚠️ 项目数据加载失败:", projectRes.message);
      projectList.value = [];
      projectOptions.value = [];
    }
  } catch (error) {
    console.error("❌ 项目数据加载异常:", error);
    ElMessage.warning("项目数据加载失败，将继续加载其他数据");
    projectList.value = [];
    projectOptions.value = [];
  }
};

// 加载销售部门列表
const loadSellDeptList = async () => {
  try {
    const sellDeptRes = await baseDataApi.getSellDeptList();
    if (sellDeptRes.code === 200) {
      sellDeptList.value = sellDeptRes.data || [];
    } else {
      console.warn("⚠️ 销售部门数据加载失败:", sellDeptRes.message);
      sellDeptList.value = [];
    }
  } catch (error) {
    console.error("❌ 销售部门数据加载异常:", error);
    ElMessage.warning("销售部门数据加载失败，将继续加载其他数据");
    sellDeptList.value = [];
  }
};

// 加载商铺类型列表
const loadShopTypeList = async () => {
  try {
    console.log("🔍 开始加载商铺类型数据...");

    const response = await fetch(
      "http://192.168.0.135:4555/bh-asset/api/ShopTypeDef/GetShopType",
      {
        method: "GET",
        headers: {
          accept: "*/*",
          "accept-language": "zh-CN,zh;q=0.9"
        }
      }
    );

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }

    const result = await response.json();
    console.log("🏪 商铺类型响应:", result);

    if (result && result.Success) {
      const shopTypes = JSON.parse(result.Data1 || "[]");
      shopTypeOptions.value = shopTypes;
      console.log(`✅ 获取到 ${shopTypes.length} 种商铺类型`);
    } else {
      console.warn(
        "⚠️ 商铺类型数据加载失败:",
        result.message || result.ErrorMessage
      );
      shopTypeOptions.value = [];
    }
  } catch (error) {
    console.error("❌ 商铺类型数据加载异常:", error);
    ElMessage.warning("商铺类型数据加载失败，将继续加载其他数据");
    shopTypeOptions.value = [];
  }
};

// 加载销售口径列表
const loadSaleCaliberList = async () => {
  try {
    console.log("🔍 开始加载销售口径数据...");

    const response = await fetch(
      "http://192.168.0.135:4555/bh-pay/api/TermialType/FindPage?page=1&rows=100000000",
      {
        method: "GET",
        headers: {
          accept: "*/*",
          "accept-language": "zh-CN,zh;q=0.9"
        }
      }
    );

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}: ${response.statusText}`);
    }

    const result = await response.json();
    console.log("📊 销售口径响应:", result);

    if (result && result.Status === 1) {
      const saleTypes = result.Data.dt1 || [];
      saleCaliberOptions.value = saleTypes;
      console.log(`✅ 获取到 ${saleTypes.length} 种销售口径`);
    } else {
      console.warn("⚠️ 销售口径数据加载失败:", result.message || "未知错误");
      saleCaliberOptions.value = [];
    }
  } catch (error) {
    console.error("❌ 销售口径数据加载异常:", error);
    ElMessage.warning("销售口径数据加载失败，将继续加载其他数据");
    saleCaliberOptions.value = [];
  }
};

// 加载签约公司列表
const loadCompanyList = async () => {
  try {
    const companyRes = await baseDataApi.getCompanyList();
    if (companyRes.code === 200) {
      companyOptions.value = companyRes.data || [];
    } else {
      console.warn("⚠️ 签约公司数据加载失败:", companyRes.message);
      companyOptions.value = [];
    }
  } catch (error) {
    console.error("❌ 签约公司数据加载异常:", error);
    ElMessage.warning("签约公司数据加载失败，将继续加载其他数据");
    companyOptions.value = [];
  }
};

// 加载租金规则列表
const loadRentRules = async () => {
  try {
    console.log("🔍 开始加载租金规则数据...");

    const rentRulesRes = await leaseContractApi.getRentRules();
    if (rentRulesRes.code === 200) {
      rentRules.value = rentRulesRes.data || [];
      console.log(`✅ 获取到 ${rentRules.value.length} 种租金规则`);
    } else {
      console.warn("⚠️ 租金规则数据加载失败:", rentRulesRes.message);
      rentRules.value = [];
    }
  } catch (error) {
    console.error("❌ 租金规则数据加载异常:", error);
    ElMessage.warning("租金规则数据加载失败，将继续加载其他数据");
    rentRules.value = [];
  }
};

// 加载收费规则列表
const loadChargeRules = async () => {
  try {
    console.log("🔍 开始加载收费规则数据...");

    const chargeRulesRes = await baseDataApi.getChargeRules();
    console.log("🔧 收费规则API响应:", chargeRulesRes);

    if (chargeRulesRes.code === 200) {
      chargeRuleList.value = chargeRulesRes.data || [];
      console.log(
        `✅ 获取到 ${chargeRuleList.value.length} 种收费规则:`,
        chargeRuleList.value
      );
    } else {
      console.warn("⚠️ 收费规则数据加载失败:", chargeRulesRes.message);
      // 保持默认的硬编码数据
      chargeRuleList.value = [
        { ID: "1", NAME: "按月收费" },
        { ID: "2", NAME: "按季收费" },
        { ID: "3", NAME: "按年收费" }
      ];
    }
  } catch (error) {
    console.error("❌ 收费规则数据加载异常:", error);
    ElMessage.warning("收费规则数据加载失败，将使用默认数据");
    chargeRuleList.value = [
      { ID: "1", NAME: "按月收费" },
      { ID: "2", NAME: "按季收费" },
      { ID: "3", NAME: "按年收费" }
    ];
  }
};

// 加载滞纳金规则列表
const loadLateRules = async () => {
  try {
    console.log("🔍 开始加载滞纳金规则数据...");

    const lateRulesRes = await baseDataApi.getLateRules();
    console.log("🔧 滞纳金规则API响应:", lateRulesRes);

    if (lateRulesRes.code === 200) {
      lateRules.value = lateRulesRes.data || [];
      console.log(
        `✅ 获取到 ${lateRules.value.length} 种滞纳金规则:`,
        lateRules.value
      );
    } else {
      console.warn("⚠️ 滞纳金规则数据加载失败:", lateRulesRes.message);
      // 保持默认的硬编码数据
      lateRules.value = [
        { ID: "1", Name: "按日计算滞纳金" },
        { ID: "2", Name: "按月计算滞纳金" }
      ];
    }
  } catch (error) {
    console.error("❌ 滞纳金规则数据加载异常:", error);
    ElMessage.warning("滞纳金规则数据加载失败，将使用默认数据");
    lateRules.value = [
      { ID: "1", Name: "按日计算滞纳金" },
      { ID: "2", Name: "按月计算滞纳金" }
    ];
  }
};

// 初始化
onMounted(async () => {
  // 首先初始化平台配置
  await initPlatformConfig();

  // 然后初始化数据和执行查询
  await initializeData();
  await handleSearch();
});

// 品牌管理方法
const addBrand = brand => {
  brands.value.push(brand);
};

const removeBrand = index => {
  brands.value.splice(index, 1);
  // 如果删除的是主营品牌，自动设置第一个为主营
  if (
    brands.value.length > 0 &&
    !brands.value.some(item => item.BJ_MAIN === 1)
  ) {
    brands.value[0].BJ_MAIN = 1;
  }
};

// 业态管理方法
const addBusiness = business => {
  businessTypes.value.push(business);
};

const removeBusiness = index => {
  businessTypes.value.splice(index, 1);
};

// 铺位管理方法
const removeUnitInfo = index => {
  unitInfos.value.splice(index, 1);

  // 删除铺位后重新计算面积
  if (shopInfoList.value.length > 0) {
    const totalArea = unitInfos.value.reduce(
      (sum, unit) => sum + parseFloat(unit.USE_AREA || 0),
      0
    );
    shopInfoList.value[0].SHOP_AREA = totalArea;

    // 更新租赁面积和物业面积
    formData.LEASE_AREA = totalArea.toFixed(2);
    formData.PM_AREA = totalArea.toFixed(2);
  }
};

// 结算信息相关扣率管理方法
const addRateGroup = () => {
  rentGroups.value.push({
    GROUP_NO: "",
    REMARKS: ""
  });
};

const deleteRateGroup = index => {
  const groupNo = rentGroups.value[index].GROUP_NO;
  rentGroups.value.splice(index, 1);

  // 同时删除相关的扣率数据
  rentRates.value = rentRates.value.filter(rate => rate.GROUP_NO !== groupNo);
};

const generateSettlementRates = () => {
  if (rentGroups.value.length === 0) {
    ElMessage.warning("请先添加扣率组");
    return;
  }

  if (timeSegments.value.length === 0) {
    ElMessage.warning("请先生成时间段");
    return;
  }

  const rates = [];
  rentGroups.value.forEach(group => {
    timeSegments.value.forEach(segment => {
      rates.push({
        GROUP_NO: group.GROUP_NO,
        REMARKS: group.REMARKS,
        INX: segment.INX,
        SALES_AMOUNT1: 0,
        SALES_AMOUNT2: 0,
        SETTLEMENT_RATE: 0,
        FIXED_RENT: 0
      });
    });
  });

  rentRates.value = rates;
  ElMessage.success("扣率数据生成成功");
};

const addSettlementRate = () => {
  if (rentGroups.value.length === 0) {
    ElMessage.warning("请先添加扣率组");
    return;
  }

  if (timeSegments.value.length === 0) {
    ElMessage.warning("请先生成时间段");
    return;
  }

  rentRates.value.push({
    GROUP_NO: rentGroups.value[0]?.GROUP_NO || "",
    REMARKS: rentGroups.value[0]?.REMARKS || "",
    INX: timeSegments.value[0]?.INX || 1,
    SALES_AMOUNT1: 0,
    SALES_AMOUNT2: 0,
    SETTLEMENT_RATE: 0,
    FIXED_RENT: 0
  });
};

const deleteSettlementRate = index => {
  rentRates.value.splice(index, 1);
};

const onRateGroupChange = index => {
  const rate = rentRates.value[index];
  const group = rentGroups.value.find(g => g.GROUP_NO === rate.GROUP_NO);
  if (group) {
    rate.REMARKS = group.REMARKS;
  }
};

// 租金分解相关方法
const decomposeRent = () => {
  if (rentStandards.value.length === 0) {
    ElMessage.warning("请先生成租金标准");
    return;
  }

  const decomposition = rentStandards.value.map(standard => ({
    INX: standard.INX,
    START_DATE: standard.START_DATE,
    END_DATE: standard.END_DATE,
    RENT: standard.RENTAL_AMOUNT || 0,
    DEDUCT_AMT: 0,
    DEDUCT_RENT: standard.RENTAL_AMOUNT || 0,
    MARK_LIQUIDATION: false
  }));

  rentDecomposition.value = decomposition;
  ElMessage.success("租金分解完成");
};

const calculateDeductRent = index => {
  const item = rentDecomposition.value[index];
  if (item) {
    const rent = parseFloat(item.RENT) || 0;
    const deductAmt = parseFloat(item.DEDUCT_AMT) || 0;
    item.DEDUCT_RENT = (rent - deductAmt).toFixed(2);
  }
};

const toggleClearFlag = index => {
  const item = rentDecomposition.value[index];
  if (item) {
    item.MARK_LIQUIDATION = !item.MARK_LIQUIDATION;
  }
};

// 服务管理费相关方法
const generateServiceFee = () => {
  if (timeSegments.value.length === 0) {
    ElMessage.warning("请先生成时间段");
    return;
  }

  const standards = timeSegments.value.map(segment => ({
    INX: segment.INX,
    START_DATE: segment.START_DATE,
    END_DATE: segment.END_DATE,
    IMF_UNIT_PRICE: 0,
    IMF_AREA: formData.LEASE_AREA || 0,
    IMF_AMOUNT: 0
  }));

  serviceStandards.value = standards;
  ElMessage.success("服务管理费标准生成成功");
};

const addServiceRateGroup = () => {
  serviceGroups.value.push({
    GROUP_NO: "",
    REMARKS: ""
  });
};

const deleteServiceRateGroup = index => {
  const groupNo = serviceGroups.value[index].GROUP_NO;
  serviceGroups.value.splice(index, 1);

  // 同时删除相关的扣率数据
  serviceRates.value = serviceRates.value.filter(
    rate => rate.GROUP_NO !== groupNo
  );
};

const addPropertyRateGroup = () => {
  propertyGroups.value.push({
    GROUP_NO: "",
    REMARKS: ""
  });
};

const deletePropertyRateGroup = index => {
  const groupNo = propertyGroups.value[index].GROUP_NO;
  propertyGroups.value.splice(index, 1);

  // 同时删除相关的扣率数据
  propertyRates.value = propertyRates.value.filter(
    rate => rate.GROUP_NO !== groupNo
  );
};

// 详情页面中的变更操作
const handleModifyAction = async () => {
  // 权限检查：在执行变更前检查用户是否有变更权限
  try {
    const { hasButtonPermissionForPath } = await import(
      "@/utils/permission-helper"
    );
    const hasModifyPermission = hasButtonPermissionForPath(
      "/my-page/lease-contract",
      "modify"
    );

    if (!hasModifyPermission) {
      ElMessage.warning({
        message: "您没有变更合同的权限，请联系管理员申请权限",
        duration: 3000,
        showClose: true
      });
      return;
    }
  } catch (error) {
    console.error("权限检查失败:", error);
  }

  try {
    await ElMessageBox.confirm(
      `确定要变更合同号为 ${selectedId.value} 的合同吗？`,
      "变更确认",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }
    );

    ElMessage.success(`合同 ${selectedId.value} 变更申请已提交`);
    // 这里可以添加实际的变更逻辑
  } catch (error) {
    if (error !== "cancel") {
      console.error("变更操作失败:", error);
      ElMessage.error("变更操作失败");
    }
  }
};

// 详情页面中的续签操作
const handleRenewalAction = async () => {
  // 权限检查：在执行续签前检查用户是否有续签权限
  try {
    const { hasButtonPermissionForPath } = await import(
      "@/utils/permission-helper"
    );
    const hasRenewalPermission = hasButtonPermissionForPath(
      "/my-page/lease-contract",
      "renewal"
    );

    if (!hasRenewalPermission) {
      ElMessage.warning({
        message: "您没有续签合同的权限，请联系管理员申请权限",
        duration: 3000,
        showClose: true
      });
      return;
    }
  } catch (error) {
    console.error("权限检查失败:", error);
  }

  try {
    await ElMessageBox.confirm(
      `确定要续签合同号为 ${selectedId.value} 的合同吗？`,
      "续签确认",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      }
    );

    ElMessage.success(`合同 ${selectedId.value} 续签申请已提交`);
    // 这里可以添加实际的续签逻辑
  } catch (error) {
    if (error !== "cancel") {
      console.error("续签操作失败:", error);
      ElMessage.error("续签操作失败");
    }
  }
};
</script>

<style lang="scss" scoped>
/* 响应式设计 */
@media (width <= 768px) {
  .card-header {
    flex-direction: column;
    gap: 12px;
    align-items: flex-start;
  }

  .header-actions {
    justify-content: flex-start;
    width: 100%;
  }

  .contract-info-bar {
    flex-direction: column;
    gap: 12px;
    align-items: flex-start;
  }
}

.main {
  display: flex;
  flex-direction: column;
  height: 100vh;
  padding: 0;
}

.search-page,
.form-page {
  display: flex;
  flex: 1;
  flex-direction: column;
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.header-left {
  display: flex;
  align-items: center;
}

.header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.status-info {
  margin-left: 16px;
  font-size: 14px;
  color: var(--el-text-color-regular);
}

.info-icon {
  margin-left: 8px;
  color: var(--el-color-primary);
  cursor: pointer;
}

.detail-info {
  font-size: 12px;
  line-height: 1.5;
}

.contract-info-bar {
  display: flex;
  gap: 24px;
  align-items: center;
  padding: 12px 16px;
  margin-bottom: 16px;
  background: var(--el-fill-color-light);
  border-radius: 4px;
}

.contract-info-item {
  display: flex;
  gap: 8px;
  align-items: center;
}

.contract-info-item label {
  font-weight: 500;
  color: var(--el-text-color-regular);
  white-space: nowrap;
}

.contract-number {
  font-weight: 600;
  color: var(--el-color-primary);
}

.manual-contract-number {
  color: var(--el-text-color-primary);
}

.form-tabs {
  :deep(.el-tabs__header) {
    margin-bottom: 16px;
  }

  :deep(.el-tabs__content) {
    padding: 0;
  }
}

/* 状态样式 */
.status-pending {
  color: var(--el-color-warning);
}

.status-approved {
  color: var(--el-color-success);
}

.status-rejected {
  color: var(--el-color-danger);
}

.status-active {
  color: var(--el-color-primary);
}
</style>
