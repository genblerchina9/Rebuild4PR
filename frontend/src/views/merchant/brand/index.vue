<template>
  <div class="app-container">
    <!-- 搜索条件 -->
    <el-form :model="queryParams" ref="queryFormRef" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item :label="t('merchant.brand.keyword')" prop="keyword">
        <el-input
          v-model="queryParams.keyword"
          :placeholder="t('merchant.brand.keywordPlaceholder')"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item :label="t('merchant.brand.brandType')" prop="brandType">
        <el-select v-model="queryParams.brandType" :placeholder="t('common.all')" clearable style="width: 140px">
          <el-option :label="t('merchant.brand.typeAnchor')" value="ANCHOR" />
          <el-option :label="t('merchant.brand.typeSubAnchor')" value="SUB_ANCHOR" />
          <el-option :label="t('merchant.brand.typeStandard')" value="STANDARD" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.brand.approvalStatus')" prop="approvalStatus">
        <el-select v-model="queryParams.approvalStatus" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('merchant.brand.approvalPending')" value="PENDING" />
          <el-option :label="t('merchant.brand.approvalApproved')" value="APPROVED" />
          <el-option :label="t('merchant.brand.approvalRejected')" value="REJECTED" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('merchant.brand.cooperationStatus')" prop="cooperationStatus">
        <el-select v-model="queryParams.cooperationStatus" :placeholder="t('common.all')" clearable style="width: 120px">
          <el-option :label="t('merchant.brand.coopAvailable')" value="AVAILABLE" />
          <el-option :label="t('merchant.brand.coopIntention')" value="INTENTION" />
          <el-option :label="t('merchant.brand.coopCooperating')" value="COOPERATING" />
          <el-option :label="t('merchant.brand.coopSuspended')" value="SUSPENDED" />
          <el-option :label="t('merchant.brand.coopBlacklisted')" value="BLACKLISTED" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleQuery">{{ t('common.search') }}</el-button>
        <el-button @click="resetQuery">{{ t('common.reset') }}</el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          @click="handleAdd"
          v-hasPermi="['merchant:brand:add']"
        ><template #icon><Plus :size="14" /></template>{{ t('common.add') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          :disabled="multiple"
          @click="handleBatchDelete"
          v-hasPermi="['merchant:brand:remove']"
        ><template #icon><Trash2 :size="14" /></template>{{ t('common.delete') }}</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          @click="showSearch = !showSearch"
        ><template #icon><component :is="showSearch ? 'EyeOff' : 'Eye'" :size="14" /></template>{{ showSearch ? t('merchant.common.hideSearch') : t('merchant.common.showSearch') }}</el-button>
      </el-col>
    </el-row>

    <!-- 数据表格 -->
    <el-table v-loading="loading" :data="brandList" @selection-change="handleSelectionChange" border stripe>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column :label="t('merchant.brand.brandName')" align="center" prop="brandName" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.brand.brandCode')" align="center" prop="brandCode" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.brand.brandLevel')" align="center" prop="brandLevel" sortable>
        <template #default="scope">
          <el-tag :type="getBrandLevelType(scope.row.brandLevel)">
            {{ getBrandLevelLabel(scope.row.brandLevel) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.brand.brandType')" align="center" prop="brandType" width="100" sortable>
        <template #default="scope">
          <el-tag v-if="scope.row.brandType" :type="getBrandTypeTagType(scope.row.brandType)" size="small">
            {{ getBrandTypeLabel(scope.row.brandType) }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.brand.contactPerson')" align="center" prop="contactPerson" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.brand.contactPhone')" align="center" prop="contactPhone" sortable show-overflow-tooltip />
      <el-table-column :label="t('merchant.brand.isPreferred')" align="center" prop="isPreferred" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.isPreferred === 1 ? 'success' : 'info'" size="small">
            {{ scope.row.isPreferred === 1 ? t('common.yes') : t('common.no') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.brand.isAlternative')" align="center" prop="isAlternative" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.isAlternative === 1 ? 'warning' : 'info'" size="small">
            {{ scope.row.isAlternative === 1 ? t('common.yes') : t('common.no') }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.brand.approvalStatus')" align="center" prop="approvalStatus" width="90" sortable>
        <template #default="scope">
          <el-tag :type="getApprovalTagType(scope.row.approvalStatus)" size="small">
            {{ getApprovalLabel(scope.row.approvalStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('merchant.brand.cooperationStatus')" align="center" prop="cooperationStatus" width="100" sortable>
        <template #default="scope">
          <el-tag :type="getCooperationTagType(scope.row.cooperationStatus)" size="small">
            {{ getCooperationLabel(scope.row.cooperationStatus) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.createTime')" align="center" prop="createTime" width="180" sortable>
        <template #default="scope">
          <span>{{ formatDateTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column :label="t('common.operation')" align="center" width="120" fixed="right">
        <template #default="scope">
          <div class="op-cell">
            <el-button link type="primary" size="small" @click="handleView(scope.row)" v-hasPermi="['merchant:brand:query']">{{ t('common.detail') }}</el-button>
            <el-dropdown trigger="click" @command="(command) => handleCommand(command, scope.row)">
              <el-button link type="info" size="small" class="op-more">
                <Icon name="MoreVertical" :size="14" />
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="edit" v-if="permissionStore.hasAnyPermission(['merchant:brand:edit'])">
                    <Icon name="Pencil" :size="14" style="margin-right: 6px;" />
                    {{ t('common.edit') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" v-if="permissionStore.hasBtnPermission('merchant:brand:remove')">
                    <Icon name="Trash2" :size="14" style="margin-right: 6px; color: var(--danger);" />
                    {{ t('common.delete') }}
                  </el-dropdown-item>
                  <el-dropdown-item command="approve" v-if="scope.row.approvalStatus === 'PENDING'" divided>{{ t('merchant.brand.approvePass') }}</el-dropdown-item>
                  <el-dropdown-item command="reject" v-if="scope.row.approvalStatus === 'PENDING'">{{ t('merchant.brand.approveReject') }}</el-dropdown-item>
                  <el-dropdown-item command="suspend" v-if="scope.row.cooperationStatus === 'AVAILABLE' || scope.row.cooperationStatus === 'COOPERATING'" divided>{{ t('merchant.brand.suspendCooperation') }}</el-dropdown-item>
                  <el-dropdown-item command="resume" v-if="scope.row.cooperationStatus === 'SUSPENDED'">{{ t('merchant.brand.resumeCooperation') }}</el-dropdown-item>
                  <el-dropdown-item command="blacklist" v-if="scope.row.cooperationStatus !== 'BLACKLISTED'" divided>{{ t('merchant.brand.addToBlacklist') }}</el-dropdown-item>
                  <el-dropdown-item command="unblacklist" v-if="scope.row.cooperationStatus === 'BLACKLISTED'">{{ t('merchant.brand.removeFromBlacklist') }}</el-dropdown-item>
                  <el-dropdown-item command="setPreferred" v-if="scope.row.isPreferred === 0" divided>{{ t('merchant.brand.setPreferred') }}</el-dropdown-item>
                  <el-dropdown-item command="cancelPreferred" v-if="scope.row.isPreferred === 1">{{ t('merchant.brand.cancelPreferred') }}</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-container">
      <el-pagination
        v-show="total > 0"
        v-model:current-page="queryParams.page"
        v-model:page-size="queryParams.size"
        :page-sizes="[10, 20, 50, 100]"
        :total="total"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="getList"
        @current-change="getList"
      />
    </div>

    <!-- 添加或修改品牌对话框 -->
    <el-dialog :title="title" v-model="open" width="750px" append-to-body destroy-on-close top="5vh" :close-on-click-modal="false" class="brand-form-dialog">
      <el-form ref="brandRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.brandName')" prop="brandName">
              <el-input v-model="form.brandName" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.brandName')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.brandCode')" prop="brandCode">
              <el-input v-model="form.brandCode" disabled :placeholder="form.id ? '' : t('merchant.brand.autoGenerate') || '自动生成'" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.brandLevel')" prop="brandLevel">
              <el-select v-model="form.brandLevel" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.brand.brandLevel')" style="width: 100%" :teleported="false">
                <el-option
                  v-for="dict in brandLevelOptions"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.industry')" prop="industryId">
              <el-select v-model="form.industryId" :placeholder="t('merchant.common.pleaseSelect')" style="width: 100%" :teleported="false">
                <el-option
                  v-for="item in industryOptions"
                  :key="item.id"
                  :label="item.name"
                  :value="item.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.contactPerson')" prop="contactPerson">
              <el-input v-model="form.contactPerson" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactPerson')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.contactPhone')" prop="contactPhone">
              <el-input v-model="form.contactPhone" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactPhone')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.contactEmail')" prop="contactEmail">
              <el-input v-model="form.contactEmail" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.contactEmail')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.foundingYear')" prop="foundingYear">
              <el-input-number v-model="form.foundingYear" :min="1900" :max="2100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.brand.headquarters')" prop="headquarters">
              <el-input v-model="form.headquarters" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.headquarters')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.brand.brandDescription')" prop="brandDescription">
              <el-input v-model="form.brandDescription" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.brandDescription')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.brand.website')" prop="website">
              <el-input v-model="form.website" :placeholder="t('merchant.common.pleaseInput') + t('merchant.brand.website')" />
            </el-form-item>
          </el-col>
        </el-row>
        <!-- 合作案例 -->
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.brand.cooperationCases')" prop="cooperationCases">
              <el-input v-model="form.cooperationCases" type="textarea" :rows="2" :placeholder="t('merchant.brand.cooperationCasesPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <!-- 经营条件 -->
        <el-divider content-position="left">{{ t('merchant.brand.businessConditions') }}</el-divider>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.brandType')" prop="brandType">
              <el-select v-model="form.brandType" :placeholder="t('merchant.common.pleaseSelect') + t('merchant.brand.brandType')" style="width: 100%" :teleported="false">
                <el-option :label="t('merchant.brand.typeAnchor')" value="ANCHOR" />
                <el-option :label="t('merchant.brand.typeSubAnchor')" value="SUB_ANCHOR" />
                <el-option :label="t('merchant.brand.typeStandard')" value="STANDARD" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.rentTolerance')" prop="rentTolerance">
              <el-input-number v-model="form.rentTolerance" :min="0" :precision="2" :controls="false" :placeholder="t('merchant.brand.rentToleranceUnit')" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.minArea')" prop="minArea">
              <el-input-number v-model="form.minArea" :min="0" :precision="2" :controls="false" :placeholder="t('common.squareMeter')" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.maxArea')" prop="maxArea">
              <el-input-number v-model="form.maxArea" :min="0" :precision="2" :controls="false" :placeholder="t('common.squareMeter')" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.needExhaust')" prop="needExhaust">
              <el-switch v-model="form.needExhaust" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.needPower')" prop="needPower">
              <el-switch v-model="form.needPower" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('merchant.brand.powerDemand')" prop="powerDemand">
              <el-input v-model="form.powerDemand" :placeholder="t('merchant.brand.powerDemandPlaceholder')" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">{{ t('merchant.brand.statusAndSettings') }}</el-divider>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.preferredBrand')" prop="isPreferred">
              <el-switch v-model="form.isPreferred" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.alternativeBrand')" prop="isAlternative">
              <el-switch v-model="form.isAlternative" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item :label="t('merchant.brand.sortOrder')" prop="sortOrder">
              <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item :label="t('common.remark')" prop="remark">
              <el-input v-model="form.remark" type="textarea" :rows="2" :placeholder="t('merchant.common.pleaseInput') + t('common.remark')" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">{{ t('common.confirm') }}</el-button>
          <el-button @click="cancel">{{ t('common.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 品牌详情对话框 -->
    <el-dialog
      :title="t('merchant.brand.brandDetail')"
      v-model="detailOpen"
      width="750px"
      top="6vh"
      append-to-body
      destroy-on-close
      class="brand-detail-dialog"
    >
      <el-scrollbar max-height="70vh">
        <!-- 基本信息 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.brand.basicInfo') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.brand.brandName')">{{ form.brandName }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.brandCode')">{{ form.brandCode }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.brandLevel')">
              <el-tag :type="getBrandLevelType(form.brandLevel)">{{ getBrandLevelLabel(form.brandLevel) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.industry')">{{ getIndustryName(form.industryId) }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.brandType')">
              <el-tag v-if="form.brandType" :type="getBrandTypeTagType(form.brandType)" size="small">{{ getBrandTypeLabel(form.brandType) }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.brandDescription')" :span="2">
              <div class="text-content">{{ form.brandDescription || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 联系方式 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.brand.contactInfo') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.brand.contactPerson')">{{ form.contactPerson || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.contactPhone')">{{ form.contactPhone || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.contactEmail')" :span="2">{{ form.contactEmail || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.website')" :span="2">{{ form.website || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.headquarters')" :span="2">{{ form.headquarters || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.foundingYear')">{{ form.foundingYear || '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.cooperationCases')">
              <div class="text-content">{{ form.cooperationCases || '-' }}</div>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 经营条件 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.brand.businessCondition') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.brand.areaRange')">{{ form.minArea != null || form.maxArea != null ? `${form.minArea || 0} ~ ${form.maxArea || 0} ${t('common.squareMeter')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.rentTolerance')">{{ form.rentTolerance != null ? `${form.rentTolerance} ${t('merchant.brand.rentToleranceUnit')}` : '-' }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.needExhaust')">{{ form.needExhaust === 1 ? t('common.yes') : t('common.no') }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.needPower')">{{ form.needPower === 1 ? t('common.yes') : t('common.no') }}</el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.powerDemand')" :span="2">{{ form.powerDemand || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 状态与设置 -->
        <el-card shadow="never" class="detail-card">
          <template #header>
            <span class="group-title">{{ t('merchant.brand.statusAndSettings') }}</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item :label="t('merchant.brand.preferredBrand')">
              <el-tag :type="form.isPreferred === 1 ? 'success' : 'info'">{{ form.isPreferred === 1 ? t('common.yes') : t('common.no') }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.alternativeBrand')">
              <el-tag :type="form.isAlternative === 1 ? 'warning' : 'info'">{{ form.isAlternative === 1 ? t('common.yes') : t('common.no') }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.approvalStatus')">
              <el-tag :type="getApprovalTagType(form.approvalStatus)">{{ getApprovalLabel(form.approvalStatus) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('merchant.brand.cooperationStatus')">
              <el-tag :type="getCooperationTagType(form.cooperationStatus)">{{ getCooperationLabel(form.cooperationStatus) }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item :label="t('common.createTime')">{{ formatDateTime(form.createTime) }}</el-descriptions-item>
            <el-descriptions-item :label="t('common.remark')">{{ form.remark || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-scrollbar>
      <template #footer>
        <el-button @click="detailOpen = false">{{ t('common.close') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="MerchantBrand">
import { ref, reactive, toRefs, computed } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePermissionStore } from '@/stores/permission'
import Icon from '@/components/Icon/index.vue'
import { getBrandPage, getBrandById, createBrand, updateBrand, deleteBrand, updateApprovalStatus, updateCooperationStatus } from "@/api/merchant/brand"
import { generateNextCode } from "@/api/system/codeRule"

const { t } = useI18n()

const permissionStore = usePermissionStore()

// 表单引用
const brandRef = ref(null)
const queryFormRef = ref(null)

const brandList = ref([])
const open = ref(false)
const detailOpen = ref(false)
const loading = ref(true)
const showSearch = ref(true)
const ids = ref([])
const single = ref(true)
const multiple = ref(true)
const total = ref(0)
const title = ref("")

// 品牌等级选项
const brandLevelOptions = computed(() => [
  { label: t('merchant.brand.levelInternational'), value: "INTERNATIONAL", type: "danger" },
  { label: t('merchant.brand.levelNational'), value: "NATIONAL", type: "warning" },
  { label: t('merchant.brand.levelOrdinary'), value: "ORDINARY", type: "info" }
])

// 行业选项（id 用 string，匹配后端 Long→String 的返回值）
const industryOptions = computed(() => [
  { id: '1', name: t('merchant.industry.food') },
  { id: '2', name: t('merchant.industry.retail') },
  { id: '3', name: t('merchant.industry.entertainment') },
  { id: '4', name: t('merchant.industry.service') },
  { id: '5', name: t('merchant.industry.children') },
  { id: '6', name: t('merchant.industry.other') }
])

function getIndustryName(industryId) {
  if (!industryId) return '-'
  const item = industryOptions.value.find(opt => opt.id == industryId)
  return item ? item.name : '-'
}

// 初始表单数据
const initFormData = () => ({
  id: null,
  brandName: null,
  brandCode: null,
  brandLevel: "ORDINARY",
  brandLogo: null,
  industryId: null,
  brandDescription: null,
  headquarters: null,
  foundingYear: null,
  contactPerson: null,
  contactPhone: null,
  contactEmail: null,
  website: null,
  cooperationCases: null,
  // 经营条件
  brandType: null,
  minArea: null,
  maxArea: null,
  needExhaust: 0,
  needPower: 0,
  powerDemand: null,
  rentTolerance: null,
  // 状态
  approvalStatus: 'APPROVED',
  cooperationStatus: 'AVAILABLE',
  // 其他
  isPreferred: 0,
  isAlternative: 0,
  sortOrder: 0,
  status: 1,
  remark: null,
  industryName: null
})

const data = reactive({
  form: initFormData(),
  queryParams: {
    page: 1,
    size: 10,
    keyword: null,
    brandType: null,
    approvalStatus: null,
    cooperationStatus: null
  },
  rules: {
    brandName: [
      { required: true, message: t('merchant.brand.brandNameRequired'), trigger: "blur" }
    ],
    // brandCode 由后端自动生成，前端无需必填校验
    // brandCode: [
    //   { required: true, message: t('merchant.brand.brandCodeRequired'), trigger: "blur" }
    // ],
    brandLevel: [
      { required: true, message: t('merchant.brand.brandLevelRequired'), trigger: "change" }
    ],
    industryId: [
      { required: true, message: t('merchant.brand.industryRequired'), trigger: "change" }
    ],
    contactPhone: [
      { pattern: /^1[3-9]\d{9}$/, message: t('merchant.brand.phoneInvalid'), trigger: "blur" }
    ],
    contactEmail: [
      { type: "email", message: t('merchant.brand.emailInvalid'), trigger: "blur" }
    ]
  }
})

const { queryParams, form, rules } = toRefs(data)

// 格式化日期时间
function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hours = String(date.getHours()).padStart(2, '0')
  const minutes = String(date.getMinutes()).padStart(2, '0')
  const seconds = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`
}

// 获取品牌等级标签
function getBrandLevelLabel(value) {
  const option = brandLevelOptions.value.find(item => item.value === value)
  return option ? option.label : value
}

// 获取品牌等级标签类型
function getBrandLevelType(value) {
  const option = brandLevelOptions.value.find(item => item.value === value)
  return option ? option.type : 'info'
}

// 品牌类型标签
function getBrandTypeLabel(value) {
  const map = { ANCHOR: t('merchant.brand.typeAnchor'), SUB_ANCHOR: t('merchant.brand.typeSubAnchor'), STANDARD: t('merchant.brand.typeStandard') }
  return map[value] || value || '-'
}

function getBrandTypeTagType(value) {
  const map = { ANCHOR: 'danger', SUB_ANCHOR: 'warning', STANDARD: 'info' }
  return map[value] || 'info'
}

// 审核状态
function getApprovalLabel(value) {
  const map = { PENDING: t('merchant.brand.approvalPending'), APPROVED: t('merchant.brand.approvalApproved'), REJECTED: t('merchant.brand.approvalRejected') }
  return map[value] || value || '-'
}

function getApprovalTagType(value) {
  const map = { PENDING: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[value] || 'info'
}

// 合作状态
function getCooperationLabel(value) {
  const map = { AVAILABLE: t('merchant.brand.coopAvailable'), INTENTION: t('merchant.brand.coopIntention'), COOPERATING: t('merchant.brand.coopCooperating'), SUSPENDED: t('merchant.brand.coopSuspended'), BLACKLISTED: t('merchant.brand.coopBlacklisted') }
  return map[value] || value || '-'
}

function getCooperationTagType(value) {
  const map = { AVAILABLE: 'success', INTENTION: 'primary', COOPERATING: '', SUSPENDED: 'warning', BLACKLISTED: 'danger' }
  return map[value] || 'info'
}

/** 查询品牌列表 */
function getList() {
  loading.value = true
  getBrandPage(queryParams.value).then(response => {
    brandList.value = response.data?.records || []
    total.value = Number(response.data?.total) || 0
    loading.value = false
  }).catch(() => {
    loading.value = false
  })
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 表单重置 */
function reset() {
  form.value = initFormData()
  if (brandRef.value) {
    brandRef.value.resetFields()
  }
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.value.page = 1
  getList()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.value.keyword = null
  queryParams.value.brandType = null
  queryParams.value.approvalStatus = null
  queryParams.value.cooperationStatus = null
  queryParams.value.page = 1
  if (queryFormRef.value) {
    queryFormRef.value.resetFields()
  }
  getList()
}

/** 多选框选中数据 */
function handleSelectionChange(selection) {
  ids.value = selection.map(item => item.id)
  single.value = selection.length !== 1
  multiple.value = !selection.length
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = t('merchant.brand.addBrand')
  // 自动生成品牌编码
  generateNextCode('BRAND').then(res => {
    if (res.data) {
      form.value.brandCode = res.data
    }
  }).catch(() => {
    ElMessage.warning('品牌编码自动生成失败，请稍后重试')
  })
}

/** 详情按钮操作 */
function handleView(row) {
  reset()
  const _id = row.id
  getBrandById(_id).then(response => {
    form.value = response.data
    const industry = industryOptions.value.find(item => item.id == form.value.industryId)
    form.value.industryName = industry ? industry.name : ''
    detailOpen.value = true
  })
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const _id = row.id
  getBrandById(_id).then(response => {
    form.value = response.data
    open.value = true
    title.value = t('merchant.brand.editBrand')
  })
}

/** 提交按钮 */
function submitForm() {
  brandRef.value.validate(valid => {
    if (valid) {
      if (form.value.id != null) {
        updateBrand(form.value).then(() => {
          ElMessage.success(t('merchant.common.editSuccess'))
          open.value = false
          getList()
        })
      } else {
        createBrand(form.value).then(() => {
          ElMessage.success(t('merchant.common.addSuccess'))
          open.value = false
          getList()
        })
      }
    }
  })
}

/** 删除按钮操作 */
function handleDelete(row) {
  const _id = row.id
  ElMessageBox.confirm(t('merchant.brand.deleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    return deleteBrand(_id)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

/** 批量删除 */
function handleBatchDelete() {
  if (ids.value.length === 0) {
    ElMessage.warning(t('merchant.common.selectDataFirst'))
    return
  }
  ElMessageBox.confirm(t('merchant.brand.batchDeleteConfirm'), t('merchant.common.warning'), {
    confirmButtonText: t('common.confirm'),
    cancelButtonText: t('common.cancel'),
    type: 'warning'
  }).then(() => {
    // 逐个删除
    const promises = ids.value.map(id => deleteBrand(id))
    return Promise.all(promises)
  }).then(() => {
    getList()
    ElMessage.success(t('common.deleteSuccess'))
  }).catch(() => {})
}

/** 更多操作 */
function handleCommand(command, row) {
  const _id = row.id
  if (command === 'edit') {
    handleUpdate(row)
  } else if (command === 'delete') {
    handleDelete(row)
  } else if (command === 'approve') {
    updateApprovalStatus(_id, 'APPROVED').then(() => {
      ElMessage.success(t('merchant.brand.approvedSuccess'))
      getList()
    })
  } else if (command === 'reject') {
    updateApprovalStatus(_id, 'REJECTED').then(() => {
      ElMessage.success(t('merchant.brand.rejectedSuccess'))
      getList()
    })
  } else if (command === 'suspend') {
    updateCooperationStatus(_id, 'SUSPENDED').then(() => {
      ElMessage.success(t('merchant.brand.suspendedSuccess'))
      getList()
    })
  } else if (command === 'resume') {
    updateCooperationStatus(_id, 'AVAILABLE').then(() => {
      ElMessage.success(t('merchant.brand.resumedSuccess'))
      getList()
    })
  } else if (command === 'blacklist') {
    ElMessageBox.confirm(t('merchant.brand.blacklistConfirm'), t('merchant.common.warning'), {
      confirmButtonText: t('common.confirm'), cancelButtonText: t('common.cancel'), type: 'warning'
    }).then(() => {
      return updateCooperationStatus(_id, 'BLACKLISTED')
    }).then(() => {
      ElMessage.success(t('merchant.brand.blacklistedSuccess'))
      getList()
    }).catch(() => {})
  } else if (command === 'unblacklist') {
    updateCooperationStatus(_id, 'AVAILABLE').then(() => {
      ElMessage.success(t('merchant.brand.unblacklistedSuccess'))
      getList()
    })
  } else if (command === 'setPreferred') {
    const brand = { ...row, isPreferred: 1 }
    updateBrand(brand).then(() => {
      ElMessage.success(t('merchant.common.setSuccess'))
      getList()
    })
  } else if (command === 'cancelPreferred') {
    const brand = { ...row, isPreferred: 0 }
    updateBrand(brand).then(() => {
      ElMessage.success(t('merchant.common.cancelSuccess'))
      getList()
    })
  }
}

// 初始化加载数据
getList()
</script>

<style scoped>
.app-container {
  padding: 20px;
}
.mb8 {
  margin-bottom: 8px;
}
.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
.dialog-footer {
  text-align: right;
}
.op-cell {
  display: inline-flex;
  align-items: center;
  gap: 2px;
}
.op-more {
  padding: 2px 4px !important;
}
</style>

<style lang="scss">
.brand-form-dialog .el-dialog__body {
  max-height: calc(90vh - 120px);
  overflow-y: auto;
}
.brand-detail-dialog :deep(.el-dialog__body) {
  padding: 12px 20px;
}
.detail-card {
  margin-bottom: 12px;
}
.detail-card:last-child {
  margin-bottom: 0;
}
.detail-card :deep(.el-card__header) {
  padding: 8px 16px;
  background: var(--bg-section);
  border-bottom: 1px solid var(--border-light);
}
.detail-card :deep(.el-card__body) {
  padding: 12px 16px;
}
.group-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}
.text-content {
  white-space: pre-wrap;
  line-height: 1.6;
  color: var(--text-regular);
}
</style>

