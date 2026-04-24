<template>
  <div class="payment-register-page page-container">
    <!-- Page Header -->
    <div class="page-header">
      <div class="page-header-left">
        <el-button link @click="$router.back()" class="back-btn">
          <Icon name="ArrowLeft" :size="18" />
          返回
        </el-button>
        <h1 class="page-title">{{ t('paymentMgmt.register.title') }}</h1>
      </div>
    </div>

    <!-- Card 1: Payment Info -->
    <div class="pr-card">
      <div class="pr-card-head">
        <span class="pr-card-head-title">
          <span class="pr-card-head-icon">收</span>
          {{ t('paymentMgmt.register.title') }}
        </span>
      </div>
      <div class="pr-card-body">
        <div class="form-grid">
          <!-- Merchant -->
          <div class="form-item merchant-field">
            <label class="form-label">
              {{ t('paymentMgmt.billing.merchantName') }}<span class="req">*</span>
            </label>
            <div v-if="!merchantLocked">
              <el-select
                v-model="form.merchantId"
                filterable
                remote
                reserve-keyword
                :placeholder="t('paymentMgmt.register.merchantSelect')"
                :remote-method="searchMerchant"
                :loading="merchantSearchLoading"
                style="width: 100%"
                @change="onMerchantChange"
              >
                <el-option
                  v-for="item in merchantOptions"
                  :key="item.id"
                  :label="item.merchantName"
                  :value="item.id"
                />
              </el-select>
            </div>
            <div v-else class="merchant-locked">
              <Icon name="Lock" :size="14" class="lock-icon" />
              <span class="merchant-name">{{ merchantName }}</span>
              <span class="change-btn" @click="unlockMerchant">
                {{ t('paymentMgmt.register.changeMerchant') }}
              </span>
            </div>
          </div>

          <!-- Payment Date -->
          <div class="form-item">
            <label class="form-label">
              {{ t('paymentMgmt.register.paymentDate') }}<span class="req">*</span>
            </label>
            <el-date-picker
              v-model="form.paymentDate"
              type="date"
              value-format="YYYY-MM-DD"
              style="width: 100%"
              :placeholder="t('paymentMgmt.register.paymentDate')"
            />
          </div>

          <!-- Payment Method -->
          <div class="form-item">
            <label class="form-label">{{ t('paymentMgmt.register.paymentMethod') }}</label>
            <el-select v-model="form.paymentMethod" style="width: 100%">
              <el-option label="银行转账" value="BANK" />
              <el-option label="微信" value="WECHAT" />
              <el-option label="支付宝" value="ALIPAY" />
              <el-option label="现金" value="CASH" />
              <el-option label="支票" value="CHECK" />
            </el-select>
          </div>

          <!-- Bank Receipt No -->
          <div class="form-item">
            <label class="form-label">{{ t('paymentMgmt.register.bankReceiptNo') }}</label>
            <el-input
              v-model="form.bankReceiptNo"
              :placeholder="t('paymentMgmt.register.bankReceiptNo')"
            />
          </div>

          <!-- Receiver -->
          <div class="form-item">
            <label class="form-label">{{ t('paymentMgmt.register.receiver') }}</label>
            <el-input :model-value="currentUser" readonly />
          </div>

          <!-- Remark -->
          <div class="form-item span-2">
            <label class="form-label">{{ t('paymentMgmt.register.remark') }}</label>
            <el-input
              v-model="form.remark"
              :placeholder="t('paymentMgmt.register.remark')"
            />
          </div>
        </div>
      </div>
    </div>

    <!-- Card 2: Bill Detail -->
    <div class="pr-card">
      <div class="pr-card-head">
        <span class="pr-card-head-title">
          <span class="pr-card-head-icon">账</span>
          {{ t('paymentMgmt.register.billDetail') }}
          <el-tag
            v-if="selectedBills.length > 0"
            type="warning"
            size="small"
            round
          >
            {{ selectedBills.length }} 笔
          </el-tag>
        </span>
        <el-button
          size="small"
          :disabled="!merchantLocked"
          @click="openBillDialog"
        >
          + {{ t('paymentMgmt.register.selectBill') }}
        </el-button>
      </div>
      <div class="pr-card-body" style="padding: 0">
        <!-- Empty state -->
        <div v-if="selectedBills.length === 0" class="empty-msg">
          {{ merchantLocked ? '暂未选择账单，请点击"+ 选择账单"添加' : t('paymentMgmt.register.noMerchantSelected') }}
        </div>

        <!-- Bill table -->
        <el-table
          v-else
          :data="selectedBills"
          border
          size="small"
          class="bill-table"
        >
          <el-table-column width="50" align="center">
            <template #default="{ $index }">
              <el-button
                type="danger"
                link
                size="small"
                @click="removeBill($index)"
              >
                <Icon name="X" :size="14" />
              </el-button>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.billNo')"
            prop="billNo"
            min-width="160"
          >
            <template #default="{ row }">
              <span class="link-text">{{ row.billNo }}</span>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.contractNo')"
            prop="contractNo"
            min-width="140"
          />
          <el-table-column
            :label="t('paymentMgmt.register.period')"
            prop="period"
            min-width="100"
          />
          <el-table-column
            :label="t('paymentMgmt.register.dueDate')"
            prop="dueDate"
            min-width="110"
          >
            <template #default="{ row }">
              <span :class="{ 'text-danger': isOverdue(row.dueDate) }">{{ row.dueDate }}</span>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.billAmount')"
            prop="totalAmount"
            min-width="110"
            align="right"
          >
            <template #default="{ row }">
              <span class="mono">{{ formatMoney(row.totalAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.paidAmount')"
            prop="paidAmount"
            min-width="110"
            align="right"
          >
            <template #default="{ row }">
              <span class="mono text-success">{{ formatMoney(row.paidAmount) }}</span>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.owedAmount')"
            min-width="110"
            align="right"
          >
            <template #default="{ row }">
              <span class="mono text-danger">{{ formatMoney(getOwed(row)) }}</span>
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.thisPayment')"
            min-width="130"
            align="right"
          >
            <template #default="{ row }">
              <el-input-number
                v-model="row._thisPayment"
                :min="0"
                :precision="2"
                :controls="false"
                size="small"
                style="width: 110px"
              />
            </template>
          </el-table-column>
          <el-table-column
            :label="t('paymentMgmt.register.lateFee')"
            min-width="120"
            align="right"
          >
            <template #default="{ row }">
              <el-input-number
                v-model="row._lateFee"
                :min="0"
                :precision="2"
                :controls="false"
                size="small"
                style="width: 100px"
              />
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- Footer summary -->
      <div v-if="selectedBills.length > 0" class="pr-card-foot">
        <div class="foot-item">
          <span class="foot-label">{{ t('paymentMgmt.register.billAmount') }}</span>
          <span class="foot-value brand">{{ formatMoney(summaryTotalAmount) }}</span>
        </div>
        <div class="foot-item">
          <span class="foot-label">{{ t('paymentMgmt.register.paidAmount') }}</span>
          <span class="foot-value success">{{ formatMoney(summaryPaidAmount) }}</span>
        </div>
        <div class="foot-item">
          <span class="foot-label">{{ t('paymentMgmt.register.owedAmount') }}</span>
          <span class="foot-value danger">{{ formatMoney(summaryOwedAmount) }}</span>
        </div>
        <div class="foot-item">
          <span class="foot-label">{{ t('paymentMgmt.register.thisPayment') }}</span>
          <span class="foot-value brand">{{ formatMoney(totalThisPayment) }}</span>
        </div>
        <div class="foot-item">
          <span class="foot-label">{{ t('paymentMgmt.register.lateFee') }}</span>
          <span class="foot-value">{{ formatMoney(totalLateFee) }}</span>
        </div>
      </div>
    </div>

    <!-- Card 3: Prepayment Offset (collapsible) -->
    <div class="pr-card collapse-card">
      <div class="collapse-trigger" @click="toggleCollapse('offset')">
        <div class="collapse-trigger-left">
          <span :class="['collapse-arrow', { open: collapseActiveNames.includes('offset') }]">
            <Icon name="ChevronRight" :size="12" />
          </span>
          <span class="pr-card-head-icon" style="width: 22px; height: 22px; font-size: 12px">抵</span>
          {{ t('paymentMgmt.register.prepaymentOffset') }}
        </div>
        <div class="collapse-trigger-right">
          <template v-if="merchantLocked && prepaymentBalance > 0">
            <span>{{ t('paymentMgmt.register.availableBalance') }}:
              <strong class="text-success">{{ formatMoney(prepaymentBalance) }}</strong>
            </span>
          </template>
          <template v-else-if="merchantLocked">
            <span class="text-muted">{{ t('paymentMgmt.register.noPrepayment') }}</span>
          </template>
          <template v-else>
            <span class="text-muted">{{ t('paymentMgmt.register.noMerchantSelected') }}</span>
          </template>
        </div>
      </div>
      <div :class="['collapse-body', { open: collapseActiveNames.includes('offset') }]">
        <div class="collapse-inner">
          <div class="offset-bar">
            <el-switch v-model="offsetEnabled" :disabled="prepaymentBalance <= 0" />
            <label style="font-weight: 500">使用预收款冲抵</label>
            <el-input-number
              v-model="offsetAmount"
              :min="0"
              :max="maxOffsetAmount"
              :precision="2"
              :controls="false"
              :disabled="!offsetEnabled"
              style="width: 140px"
              @change="distributeOffset"
            />
            <el-button
              size="small"
              type="primary"
              :disabled="!offsetEnabled || selectedBills.length === 0"
              @click="distributeOffset"
            >
              {{ t('paymentMgmt.register.distributeByRatio') }}
            </el-button>
            <span style="font-size: 12px; color: var(--text-3)">自动按欠款比例分配</span>
            <span
              v-if="merchantLocked && prepaymentBalance > 0"
              class="balance-info"
            >
              {{ t('paymentMgmt.register.availableBalance') }}:
              <strong class="text-success">{{ formatMoney(prepaymentBalance) }}</strong>
            </span>
          </div>

          <!-- Offset distribution table -->
          <div v-if="offsetDistribution.length > 0 && offsetAmount > 0">
            <div style="font-size: 12px; font-weight: 600; color: var(--text-2); margin-bottom: 10px">
              冲抵分配明细
            </div>
            <el-table :data="offsetDistribution" border size="small" style="font-size: 12px">
              <el-table-column label="账单编号" prop="billNo" />
              <el-table-column label="欠款金额" prop="owed" align="right">
                <template #default="{ row }">
                  <span class="mono">{{ formatMoney(row.owed) }}</span>
                </template>
              </el-table-column>
              <el-table-column label="占比" prop="pct" align="right">
                <template #default="{ row }">{{ row.pct }}%</template>
              </el-table-column>
              <el-table-column label="冲抵金额" prop="share" align="right">
                <template #default="{ row }">
                  <span class="mono" style="color: var(--primary); font-weight: 600">
                    {{ formatMoney(row.share) }}
                  </span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
      </div>
    </div>

    <!-- Card 4: Vouchers & Invoices (collapsible) -->
    <div class="pr-card collapse-card">
      <div class="collapse-trigger" @click="toggleCollapse('docs')">
        <div class="collapse-trigger-left">
          <span :class="['collapse-arrow', { open: collapseActiveNames.includes('docs') }]">
            <Icon name="ChevronRight" :size="12" />
          </span>
          <span class="pr-card-head-icon" style="width: 22px; height: 22px; font-size: 12px">证</span>
          {{ t('paymentMgmt.register.voucherAndInvoice') }}
        </div>
        <div class="collapse-trigger-right">
          <template v-if="vouchers.length > 0 || invoices.length > 0">
            <span>
              <template v-if="vouchers.length > 0">{{ vouchers.length }}个凭证</template>
              <template v-if="vouchers.length > 0 && invoices.length > 0"> &middot; </template>
              <template v-if="invoices.length > 0">{{ invoices.length }}张发票</template>
            </span>
          </template>
          <template v-else>
            <span class="text-muted">暂无相关凭证和发票</span>
          </template>
        </div>
      </div>
      <div :class="['collapse-body', { open: collapseActiveNames.includes('docs') }]">
        <div class="collapse-inner">
          <div class="file-grid">
            <div>
              <div class="file-col-title">收款凭证</div>
              <template v-if="vouchers.length > 0">
                <div v-for="vc in vouchers" :key="vc.id" class="file-card">
                  <div class="file-icon voucher-icon" @click="previewVoucher(vc)">
                    <Icon :name="vc.voucherType === 'IMAGE' ? 'Image' : 'FileText'" :size="18" />
                  </div>
                  <div class="file-info">
                    <div class="file-name link-text" @click="previewVoucher(vc)">{{ vc.fileName || '凭证' }}</div>
                    <div class="file-meta">
                      {{ formatMoney(vc.paidAmount) }} &middot; {{ getPaymentMethodLabel(vc.paymentMethod) }} &middot; {{ vc.paidDate || '' }}
                    </div>
                  </div>
                  <div class="file-actions">
                    <el-tag size="small" :type="vc.status === 'PROCESSED' ? 'success' : vc.status === 'REJECTED' ? 'danger' : 'warning'">
                      {{ getVoucherStatusLabel(vc.status) }}
                    </el-tag>
                    <template v-if="vc.status === 'PENDING'">
                      <el-button type="success" size="small" link @click="handleVoucherConfirm(vc)">通过</el-button>
                      <el-button type="danger" size="small" link @click="handleVoucherReject(vc)">驳回</el-button>
                    </template>
                  </div>
                </div>
              </template>
              <div v-else class="empty-msg" style="padding: 16px">暂无凭证</div>
            </div>
            <div>
              <div class="file-col-title">已开发票</div>
              <template v-if="invoices.length > 0">
                <div v-for="inv in invoices" :key="inv.id" class="file-card">
                  <div class="file-icon invoice-icon">
                    <Icon name="Receipt" :size="18" />
                  </div>
                  <div class="file-info">
                    <div class="file-name">{{ inv.invoiceNo || inv.requestNo || '发票' }}</div>
                    <div class="file-meta">
                      {{ inv.invoiceType || '' }} &middot; {{ formatMoney(inv.invoiceAmount || inv.totalAmount) }} &middot; {{ inv.invoiceDate || '' }}
                    </div>
                  </div>
                  <el-tag size="small" type="success">已开票</el-tag>
                </div>
              </template>
              <div v-else class="empty-msg" style="padding: 16px">暂无发票</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Bottom sticky bar -->
    <div class="bottom-bar">
      <div class="bottom-bar-content">
        <div class="summary-group">
          <div class="summary-item">
            <span class="s-label">{{ t('paymentMgmt.register.totalOwed') }}</span>
            <span class="s-value brand">{{ formatMoney(summaryOwedAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="s-label">{{ t('paymentMgmt.register.totalPayment') }}</span>
            <span class="s-value brand">{{ formatMoney(totalPaymentAmount) }}</span>
          </div>
          <div class="summary-item">
            <span class="s-label">{{ t('paymentMgmt.register.totalOffset') }}</span>
            <span class="s-value warning">{{ formatMoney(totalOffset) }}</span>
          </div>
          <div class="summary-item">
            <span class="s-label">{{ t('paymentMgmt.register.cashPayment') }}</span>
            <span class="s-value success">{{ formatMoney(cashPayment) }}</span>
          </div>
        </div>
        <div class="action-group">
          <el-button @click="$router.back()">{{ t('paymentMgmt.register.cancel') }}</el-button>
          <el-button
            type="primary"
            size="large"
            :loading="submitting"
            @click="submitPayment"
          >
            {{ t('paymentMgmt.register.confirmRegister') }}
          </el-button>
        </div>
      </div>
    </div>

    <!-- Bill Selection Dialog -->
    <el-dialog
      v-model="billDialogVisible"
      :title="t('paymentMgmt.register.selectBill')"
      width="900px"
      top="8vh"
      destroy-on-close
    >
      <div class="filter-bar">
        <el-input
          v-model="dialogSearchQuery"
          :placeholder="'搜索账单编号...'"
          clearable
          style="flex: 1"
        >
          <template #prefix>
            <Icon name="Search" :size="14" />
          </template>
        </el-input>
        <el-select
          v-model="dialogStatusFilter"
          style="width: 130px"
          :teleported="false"
        >
          <el-option label="全部状态" value="" />
          <el-option label="已确认" value="CONFIRMED" />
          <el-option label="部分收款" value="PARTIAL" />
          <el-option label="逾期" value="OVERDUE" />
        </el-select>
      </div>
      <el-table
        ref="dialogTableRef"
        :data="filteredPendingBills"
        border
        size="small"
        max-height="400"
        @selection-change="onDialogSelectionChange"
      >
        <el-table-column type="selection" width="45" />
        <el-table-column label="账单编号" prop="billNo" min-width="150">
          <template #default="{ row }">
            <span class="link-text">{{ row.billNo }}</span>
          </template>
        </el-table-column>
        <el-table-column label="合同编号" prop="contractNo" min-width="130" />
        <el-table-column label="账单周期" prop="period" min-width="90" />
        <el-table-column label="账单金额" prop="totalAmount" min-width="110" align="right">
          <template #default="{ row }">
            <span class="mono">{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="已收金额" prop="paidAmount" min-width="110" align="right">
          <template #default="{ row }">
            <span class="mono text-success">{{ formatMoney(row.paidAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="欠款金额" min-width="110" align="right">
          <template #default="{ row }">
            <span class="mono text-danger">{{ formatMoney(getOwed(row)) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="到期日" prop="dueDate" min-width="100">
          <template #default="{ row }">
            <span :class="{ 'text-danger': isOverdue(row.dueDate) }">{{ row.dueDate }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="90">
          <template #default="{ row }">
            <el-tag
              :type="statusTagType(row.status)"
              size="small"
              round
            >
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="dialog-footer">
          <div class="dialog-footer-info">
            已选择 <strong>{{ dialogSelection.length }}</strong> 笔，欠款金额
            <strong class="text-danger">{{ formatMoney(dialogSelectedOwed) }}</strong>
          </div>
          <div>
            <el-button @click="billDialogVisible = false">{{ t('paymentMgmt.register.cancel') }}</el-button>
            <el-button type="primary" @click="confirmBillSelect">确认选择</el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { paymentPlanApi } from '@/api/merchant/paymentPlan'
import { getMerchantList } from '@/api/merchant/info'
import { getContractDetail } from '@/api/merchant/contract'
import { getVouchersByPlan, processVoucher, rejectVoucher } from '@/api/merchant/paymentVoucher'
import { paymentRecordApi } from '@/api/payment/record'

const { t } = useI18n()
const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// ── Edit mode ──
const isEditMode = ref(false)
const recordId = ref(null)
const loading = ref(false)

// ── Current user ──
const currentUser = computed(() => userStore.username || '')

// ── Form state ──
const today = new Date().toISOString().slice(0, 10)
const form = reactive({
  merchantId: null,
  paymentDate: today,
  paymentMethod: 'BANK',
  bankReceiptNo: '',
  remark: ''
})

// ── Merchant ──
const merchantLocked = ref(false)
const merchantName = ref('')
const merchantOptions = ref([])
const merchantSearchLoading = ref(false)

// ── Bills ──
const selectedBills = ref([])
const pendingBills = ref([])

// ── Prepayment offset ──
const prepaymentBalance = ref(0)
const offsetEnabled = ref(false)
const offsetAmount = ref(0)
const offsetDistribution = ref([])

// ── Vouchers & Invoices ──
const vouchers = ref([])
const invoices = ref([])

// ── Collapse ──
const collapseActiveNames = ref([])

// ── Dialog state ──
const billDialogVisible = ref(false)
const dialogSearchQuery = ref('')
const dialogStatusFilter = ref('')
const dialogSelection = ref([])
const dialogTableRef = ref(null)

// ── Submit ──
const submitting = ref(false)

// ════════════ Computed ════════════

const summaryTotalAmount = computed(() =>
  selectedBills.value.reduce((s, b) => s + (Number(b.totalAmount) || 0), 0)
)

const summaryPaidAmount = computed(() =>
  selectedBills.value.reduce((s, b) => s + (Number(b.paidAmount) || 0), 0)
)

const summaryOwedAmount = computed(() =>
  selectedBills.value.reduce((s, b) => s + getOwed(b), 0)
)

const totalThisPayment = computed(() =>
  selectedBills.value.reduce((s, b) => s + (Number(b._thisPayment) || 0), 0)
)

const totalLateFee = computed(() =>
  selectedBills.value.reduce((s, b) => s + (Number(b._lateFee) || 0), 0)
)

const totalOffset = computed(() =>
  offsetEnabled.value ? (Number(offsetAmount.value) || 0) : 0
)

const totalPaymentAmount = computed(() =>
  totalThisPayment.value + totalOffset.value
)

const cashPayment = computed(() => totalThisPayment.value)

const maxOffsetAmount = computed(() => {
  const balance = prepaymentBalance.value || 0
  const owed = summaryOwedAmount.value || 0
  return Math.min(balance, owed)
})

const filteredPendingBills = computed(() => {
  let list = pendingBills.value
  if (dialogSearchQuery.value) {
    const q = dialogSearchQuery.value.toLowerCase()
    list = list.filter(b =>
      (b.billNo || '').toLowerCase().includes(q)
    )
  }
  if (dialogStatusFilter.value) {
    list = list.filter(b => b.status === dialogStatusFilter.value)
  }
  return list
})

const dialogSelectedOwed = computed(() =>
  dialogSelection.value.reduce((s, b) => s + getOwed(b), 0)
)

// ════════════ Helpers ════════════

function getOwed(bill) {
  return (Number(bill.totalAmount) || 0) - (Number(bill.paidAmount) || 0)
}

function isOverdue(dateStr) {
  if (!dateStr) return false
  return new Date(dateStr) < new Date(today)
}

function formatMoney(val) {
  const n = Number(val) || 0
  return '\u00A5' + n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function statusLabel(status) {
  const map = { CONFIRMED: '已确认', PARTIAL: '部分收款', OVERDUE: '逾期', PENDING: '待确认' }
  return map[status] || status
}

function statusTagType(status) {
  const map = { CONFIRMED: 'success', PARTIAL: 'warning', OVERDUE: 'danger', PENDING: 'info' }
  return map[status] || ''
}

function resolveImageUrl(url) {
  if (!url) return ''
  if (url.startsWith('http')) return url
  return '/api' + url
}

// ════════════ Merchant ════════════

async function searchMerchant(query) {
  if (!query || query.length < 1) {
    merchantOptions.value = []
    return
  }
  merchantSearchLoading.value = true
  try {
    const res = await getMerchantList({ merchantName: query })
    merchantOptions.value = res.data || res || []
  } catch (e) {
    merchantOptions.value = []
  } finally {
    merchantSearchLoading.value = false
  }
}

async function onMerchantChange(merchantId) {
  if (!merchantId) return
  const selected = merchantOptions.value.find(m => m.id === merchantId)
  merchantName.value = selected ? selected.merchantName : ''
  merchantLocked.value = true

  // Reset
  selectedBills.value = []
  offsetEnabled.value = false
  offsetAmount.value = 0
  offsetDistribution.value = []
  vouchers.value = []
  invoices.value = []

  // Load pending bills and prepayment balance
  try {
    const [billsRes, balanceRes] = await Promise.all([
      paymentPlanApi.getPendingByMerchant(merchantId),
      paymentPlanApi.getPrepaymentBalance(merchantId)
    ])
    pendingBills.value = (billsRes.data || billsRes || []).map(normalizeBill)
    prepaymentBalance.value = Number(balanceRes.data != null ? balanceRes.data : balanceRes) || 0
  } catch (e) {
    pendingBills.value = []
    prepaymentBalance.value = 0
    console.error('Failed to load merchant data:', e)
  }
}

function normalizeBill(raw) {
  // 账单周期：优先用 periodStart/periodEnd 拼接，其次用 yearMonth
  let period = ''
  if (raw.periodStart && raw.periodEnd) {
    const startYM = raw.periodStart.substring(0, 7)  // YYYY-MM
    const endYM = raw.periodEnd.substring(0, 7)
    period = startYM === endYM ? startYM : `${startYM} ~ ${endYM}`
  } else if (raw.periodStart) {
    period = raw.periodStart.substring(0, 7)
  } else if (raw.yearMonth) {
    period = raw.yearMonth
  }

  return {
    id: raw.id,
    billNo: raw.billNo || raw.planNo || '',
    contractNo: raw.contractNo || '',
    period: period,
    dueDate: raw.dueDate || '',
    totalAmount: Number(raw.planAmount ?? raw.totalAmount) || 0,  // 后端返回 planAmount
    paidAmount: Number(raw.paidAmount) || 0,
    status: raw.status || 'CONFIRMED',
    updateTime: raw.updateTime || null
  }
}

async function unlockMerchant() {
  if (selectedBills.value.length > 0) {
    try {
      await ElMessageBox.confirm(
        t('paymentMgmt.register.changeMerchantConfirm'),
        t('paymentMgmt.register.changeMerchant'),
        { type: 'warning' }
      )
    } catch {
      return
    }
  }
  form.merchantId = null
  merchantLocked.value = false
  merchantName.value = ''
  selectedBills.value = []
  pendingBills.value = []
  prepaymentBalance.value = 0
  offsetEnabled.value = false
  offsetAmount.value = 0
  offsetDistribution.value = []
  vouchers.value = []
  invoices.value = []
}

// ════════════ Collapse ════════════

function toggleCollapse(name) {
  const idx = collapseActiveNames.value.indexOf(name)
  if (idx >= 0) {
    collapseActiveNames.value.splice(idx, 1)
  } else {
    collapseActiveNames.value.push(name)
  }
}

// ════════════ Bill Dialog ════════════

function openBillDialog() {
  if (!merchantLocked.value) return
  dialogSearchQuery.value = ''
  dialogStatusFilter.value = ''
  dialogSelection.value = []
  billDialogVisible.value = true

  // Pre-select already selected bills
  nextTick(() => {
    if (dialogTableRef.value) {
      const selectedIds = new Set(selectedBills.value.map(b => b.id))
      pendingBills.value.forEach(row => {
        if (selectedIds.has(row.id)) {
          dialogTableRef.value.toggleRowSelection(row, true)
        }
      })
    }
  })
}

function onDialogSelectionChange(rows) {
  dialogSelection.value = rows
}

function confirmBillSelect() {
  const selectedIds = new Set(selectedBills.value.map(b => b.id))
  const newIds = new Set(dialogSelection.value.map(b => b.id))

  // Add new bills
  dialogSelection.value.forEach(b => {
    if (!selectedIds.has(b.id)) {
      selectedBills.value.push({
        ...b,
        _thisPayment: getOwed(b),
        _lateFee: 0
      })
    }
  })

  // Remove unselected bills
  selectedBills.value = selectedBills.value.filter(b => newIds.has(b.id))

  // Ensure _thisPayment and _lateFee fields exist on kept items
  selectedBills.value.forEach(b => {
    if (b._thisPayment == null) b._thisPayment = getOwed(b)
    if (b._lateFee == null) b._lateFee = 0
  })

  billDialogVisible.value = false

  // Recalculate offset if enabled
  if (offsetEnabled.value) {
    distributeOffset()
  }

  // Load vouchers/invoices
  loadVouchersAndInvoices()
}

function removeBill(index) {
  selectedBills.value.splice(index, 1)
  if (offsetEnabled.value) {
    distributeOffset()
  }
}

// ════════════ Offset Distribution ════════════

function distributeOffset() {
  if (!offsetEnabled.value || selectedBills.value.length === 0) {
    offsetDistribution.value = []
    return
  }

  let total = Number(offsetAmount.value) || 0
  const balance = prepaymentBalance.value || 0
  const totalOwed = summaryOwedAmount.value || 0

  if (total > balance) {
    total = balance
    offsetAmount.value = total
    ElMessage.warning('冲抵金额不能超过可用余额，已自动调整')
  }
  if (total > totalOwed) {
    total = totalOwed
    offsetAmount.value = total
    ElMessage.warning('冲抵金额不能超过欠款总额，已自动调整')
  }

  if (total <= 0) {
    offsetDistribution.value = []
    return
  }

  const distribution = []
  let sumDist = 0
  let maxOwedIdx = 0
  let maxOwedVal = 0

  selectedBills.value.forEach((b, i) => {
    const owed = getOwed(b)
    const share = totalOwed > 0 ? Math.round(total * owed / totalOwed * 100) / 100 : 0
    distribution.push({
      billNo: b.billNo,
      billId: b.id,
      owed: owed,
      pct: totalOwed > 0 ? (owed / totalOwed * 100).toFixed(1) : '0.0',
      share: share
    })
    sumDist += share
    if (owed > maxOwedVal) {
      maxOwedVal = owed
      maxOwedIdx = i
    }
  })

  // Tail diff correction
  const diff = Math.round((total - sumDist) * 100) / 100
  if (diff !== 0 && distribution.length > 0) {
    distribution[maxOwedIdx].share = Math.round((distribution[maxOwedIdx].share + diff) * 100) / 100
  }

  offsetDistribution.value = distribution
}

// ════════════ Vouchers & Invoices ════════════

async function loadVouchersAndInvoices() {
  if (selectedBills.value.length === 0) {
    vouchers.value = []
    invoices.value = []
    return
  }

  // Load vouchers for each selected bill
  const allVouchers = []
  for (const bill of selectedBills.value) {
    try {
      const res = await getVouchersByPlan(bill.id)
      const data = res.data || res || []
      if (Array.isArray(data)) {
        allVouchers.push(...data)
      }
    } catch {
      // Bill may have no vouchers
    }
  }
  vouchers.value = allVouchers

  // Invoices: not yet integrated, leave empty for now
  invoices.value = []
}

// ════════════ Voucher Preview & Audit ════════════

function previewVoucher(vc) {
  if (vc.fileUrl) {
    window.open(resolveImageUrl(vc.fileUrl), '_blank')
  }
}

function getPaymentMethodLabel(method) {
  const map = { BANK: '银行转账', WECHAT: '微信', ALIPAY: '支付宝', CASH: '现金', CHECK: '支票' }
  return map[method] || method || ''
}

function getVoucherStatusLabel(status) {
  const map = { PENDING: '待审核', PROCESSED: '已处理', REJECTED: '已驳回' }
  return map[status] || status
}

async function handleVoucherConfirm(vc) {
  try {
    await ElMessageBox.confirm(`确认通过凭证「${vc.fileName || '凭证'}」？`, '审核通过', { type: 'info' })
    await processVoucher(vc.id, { remark: '审核通过' })
    vc.status = 'PROCESSED'
    ElMessage.success('凭证已审核通过')
  } catch {
    // cancelled
  }
}

async function handleVoucherReject(vc) {
  try {
    const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回凭证', {
      inputType: 'textarea',
      inputPlaceholder: '请说明驳回原因',
      inputValidator: (val) => !!val || '请输入驳回原因'
    })
    if (value) {
      await rejectVoucher(vc.id, { remark: value })
      vc.status = 'REJECTED'
      ElMessage.success('凭证已驳回')
    }
  } catch {
    // cancelled
  }
}

// ════════════ Submit ════════════

async function submitPayment() {
  // Validation
  if (!merchantLocked.value || !form.merchantId) {
    ElMessage.error(t('paymentMgmt.register.noMerchantSelected'))
    return
  }
  if (selectedBills.value.length === 0) {
    ElMessage.error(t('paymentMgmt.register.noBillSelected'))
    return
  }
  if (!form.paymentDate) {
    ElMessage.error(t('paymentMgmt.register.paymentDate'))
    return
  }

  const thisTotal = totalThisPayment.value
  const offTotal = totalOffset.value

  if (thisTotal === 0 && offTotal === 0) {
    ElMessage.error(t('paymentMgmt.register.noPaymentAmount'))
    return
  }

  // Check overpayment
  const overBills = selectedBills.value.filter(b => (Number(b._thisPayment) || 0) > getOwed(b))
  if (overBills.length > 0) {
    try {
      await ElMessageBox.confirm(
        t('paymentMgmt.register.overpaymentConfirm') + ':\n' + overBills.map(b => b.billNo).join(', '),
        '确认',
        { type: 'warning' }
      )
    } catch {
      return
    }
  }

  // Build DTO
  const dto = {
    merchantId: form.merchantId,
    paymentDate: form.paymentDate,
    paymentMethod: form.paymentMethod,
    bankReceiptNo: form.bankReceiptNo,
    remark: form.remark,
    billPayments: selectedBills.value.map(b => {
      const offsetItem = offsetDistribution.value.find(d => d.billId === b.id)
      return {
        planId: b.id,
        paidAmount: Number(b._thisPayment) || 0,
        lateFeeAmount: Number(b._lateFee) || 0,
        offsetAmount: offsetItem ? offsetItem.share : 0,
        updateTime: b.updateTime
      }
    }),
    totalOffsetAmount: offTotal
  }

  submitting.value = true
  try {
    if (isEditMode.value) {
      await paymentRecordApi.update(recordId.value, dto)
      ElMessage.success('收款登记已更新')
    } else {
      await paymentRecordApi.submit(dto)
      ElMessage.success('收款登记已提交，请等待审核')
    }
    router.push('/payment/register')
  } catch (e) {
    ElMessage.error((e.response && e.response.data && e.response.data.msg) || '收款登记失败')
  } finally {
    submitting.value = false
  }
}

// ════════════ Edit Mode: Load existing data ════════════

async function loadEditData() {
  if (!recordId.value) return

  loading.value = true
  try {
    // 1. Load payment record detail
    const recordRes = await paymentRecordApi.getDetail(recordId.value)
    const record = recordRes.data || recordRes

    if (!record) {
      ElMessage.error('收款记录不存在')
      router.back()
      return
    }

    // 2. Populate form basic info
    form.merchantId = record.merchantId
    form.paymentDate = record.paymentDate
    form.paymentMethod = record.paymentMethod || 'BANK'
    form.bankReceiptNo = record.bankReceiptNo || ''
    form.remark = record.remark || ''
    merchantName.value = record.merchantName || ''
    merchantLocked.value = true

    // 3. Load merchant's pending bills (for the dialog)
    const billsRes = await paymentPlanApi.getPendingByMerchant(record.merchantId)
    pendingBills.value = (billsRes.data || billsRes || []).map(normalizeBill)

    // 4. Load prepayment balance
    const balanceRes = await paymentPlanApi.getPrepaymentBalance(record.merchantId)
    prepaymentBalance.value = Number(balanceRes.data != null ? balanceRes.data : balanceRes) || 0

    // 5. Load associated bills from payment_record_bill
    const recordBillsRes = await paymentRecordApi.getBills(recordId.value)
    const recordBills = recordBillsRes.data || recordBillsRes || []

    // 6. Populate selectedBills with the record's bills
    selectedBills.value = recordBills.map(rb => {
      // Find the bill in pendingBills to get full info
      const fullBill = pendingBills.value.find(b => b.id === rb.planId)
      if (fullBill) {
        return {
          ...fullBill,
          _thisPayment: Number(rb.paidAmount) || 0,
          _lateFee: Number(rb.lateFeeAmount) || 0,
          _offsetAmount: Number(rb.offsetAmount) || 0
        }
      }
      // If not found in pendingBills (already fully paid), create from record
      return {
        id: rb.planId,
        billNo: rb.billNo || '',
        contractNo: '',
        period: '',
        dueDate: '',
        totalAmount: 0,
        paidAmount: 0,
        status: 'CONFIRMED',
        _thisPayment: Number(rb.paidAmount) || 0,
        _lateFee: Number(rb.lateFeeAmount) || 0,
        _offsetAmount: Number(rb.offsetAmount) || 0
      }
    })

    // 7. Setup offset if applicable
    if (record.totalOffsetAmount && Number(record.totalOffsetAmount) > 0) {
      offsetEnabled.value = true
      offsetAmount.value = Number(record.totalOffsetAmount)
      // Rebuild offset distribution
      distributeOffset()
    }

    // 8. Load vouchers
    await loadVouchersAndInvoices()

    // 9. Expand the docs collapse if there are vouchers
    if (vouchers.value.length > 0) {
      collapseActiveNames.value.push('docs')
    }

  } catch (e) {
    console.error('Failed to load edit data:', e)
    ElMessage.error('加载收款记录失败')
  } finally {
    loading.value = false
  }
}

// Check for edit mode on mount
onMounted(async () => {
  const id = route.params.id
  if (id) {
    isEditMode.value = true
    recordId.value = id
    loadEditData()
    return
  }

  // Check for billId query param (from billing page)
  const billId = route.query.billId
  if (billId) {
    await loadBillAndPreselect(billId)
  }
})

// Load bill and preselect it (called when navigating from billing page)
async function loadBillAndPreselect(billId) {
  loading.value = true
  try {
    // 1. Get bill detail
    const billRes = await paymentPlanApi.getById(billId)
    console.log('[loadBillAndPreselect] billRes:', billRes)
    const bill = billRes.data || billRes

    if (!bill) {
      ElMessage.error('账单不存在')
      return
    }

    // 2. Get contractId from bill
    const contractId = bill.contractId
    console.log('[loadBillAndPreselect] contractId:', contractId)
    if (!contractId) {
      ElMessage.error('账单缺少合同信息')
      return
    }

    // 3. Get contract detail to obtain merchantId
    let merchantId = null
    try {
      const contractRes = await getContractDetail(contractId)
      console.log('[loadBillAndPreselect] contractRes:', contractRes)
      const contract = contractRes.data || contractRes
      merchantId = contract.merchantId
      console.log('[loadBillAndPreselect] merchantId from contract:', merchantId)
    } catch (e) {
      console.warn('[loadBillAndPreselect] Failed to load contract detail:', e)
    }

    if (!merchantId) {
      ElMessage.error('无法获取商户信息，请确保合同已关联商户')
      return
    }

    // 4. Set merchant info
    form.merchantId = merchantId
    merchantName.value = bill.merchantName || ''
    merchantLocked.value = true

    // 5. Load pending bills for this merchant (for the selection dialog)
    const billsRes = await paymentPlanApi.getPendingByMerchant(merchantId)
    pendingBills.value = (billsRes.data || billsRes || []).map(normalizeBill)

    // 6. Load prepayment balance
    const balanceRes = await paymentPlanApi.getPrepaymentBalance(merchantId)
    prepaymentBalance.value = Number(balanceRes.data != null ? balanceRes.data : balanceRes) || 0

    // 7. Preselect the bill
    const normalizedBill = normalizeBill(bill)
    selectedBills.value = [{
      ...normalizedBill,
      _thisPayment: getOwed(normalizedBill),
      _lateFee: 0
    }]

    // 8. Load vouchers/invoices
    await loadVouchersAndInvoices()

  } catch (e) {
    console.error('[loadBillAndPreselect] Failed to load bill:', e)
    ElMessage.error('加载账单失败: ' + (e.message || e))
  } finally {
    loading.value = false
  }
}
</script>

<style lang="scss" scoped>
// ── Variables (using system CSS vars for dark mode compatibility) ──
$brand: var(--primary);
$success: var(--success);
$warning: var(--warning);
$danger: var(--danger);

.payment-register-page {
  padding: 20px;
  padding-bottom: 100px;
}

// ── Page Header ──
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.page-header-left {
  display: flex;
  align-items: center;
  gap: 14px;
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--text-secondary);
  font-size: 14px;
  padding: 4px 8px;

  &:hover {
    color: var(--primary);
  }
}

.back-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--text-secondary);
  font-size: 14px;
  padding: 4px 8px;

  &:hover {
    color: var(--primary);
  }
}

.page-title {
  font-size: var(--font-size-page-title);
  font-weight: var(--font-weight-bold);
  letter-spacing: -0.3px;
  color: var(--text-primary);
}

// ── Card ──
.pr-card {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  margin-bottom: 16px;
  box-shadow: var(--shadow-sm);
  overflow: hidden;
}

.pr-card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  border-bottom: 1px solid var(--border-base);
  background: var(--bg-section);
}

.pr-card-head-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: var(--font-size-card-title);
  font-weight: var(--font-weight-semibold);
}

.pr-card-head-icon {
  width: 22px;
  height: 22px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-size-small);
  font-weight: var(--font-weight-bold);
  color: #fff;
  background: var(--primary);
}

.pr-card-body {
  padding: 20px;
}

.pr-card-foot {
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 12px 20px;
  border-top: 1px solid var(--border-base);
  background: var(--bg-section);
  font-size: var(--font-size-secondary);
}

.foot-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.foot-label {
  color: var(--text-secondary);
}

.foot-value {
  font-weight: var(--font-weight-semibold);

  &.brand { color: $brand; }
  &.success { color: $success; }
  &.danger { color: $danger; }
  &.warning { color: $warning; }
}

// ── Form Grid ──
.form-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 6px;

  &.span-2 {
    grid-column: span 2;
  }
}

.form-label {
  font-size: var(--font-size-small);
  color: var(--text-regular);
  font-weight: var(--font-weight-medium);

  .req {
    color: var(--danger);
    margin-left: 2px;
  }
}

// ── Merchant locked state ──
.merchant-locked {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  border: 1px solid var(--border-base);
  border-radius: var(--radius-sm);
  background: var(--bg-section);
  font-size: var(--font-size-secondary);
  font-weight: var(--font-weight-medium);

  .lock-icon {
    color: var(--text-secondary);
  }

  .merchant-name {
    flex: 1;
  }

  .change-btn {
    color: $brand;
    font-size: var(--font-size-small);
    cursor: pointer;
    font-weight: var(--font-weight-medium);

    &:hover {
      text-decoration: underline;
    }
  }
}

// ── Text utilities ──
.text-success { color: var(--success); }
.text-danger { color: var(--danger); }
.text-muted { color: var(--text-secondary); }
.mono { font-weight: var(--font-weight-medium); }
.link-text { color: $brand; font-weight: var(--font-weight-semibold); cursor: pointer; &:hover { text-decoration: underline; } }

// ── Empty state ──
.empty-msg {
  padding: 32px;
  text-align: center;
  color: var(--text-secondary);
  font-size: 13px;
}

// ── Bill table ──
.bill-table {
  :deep(.el-table__header th) {
    font-size: var(--font-size-small);
    font-weight: var(--font-weight-medium);
    color: var(--text-secondary);
    background: var(--bg-section);
  }
}

// ── Collapse ──
.collapse-card {
  cursor: default;
}

.collapse-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  cursor: pointer;
  user-select: none;
  transition: background 0.1s;

  &:hover {
    background: var(--bg-section);
  }
}

.collapse-trigger-left {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: var(--font-weight-semibold);
  font-size: var(--font-size-card-title);
}

.collapse-trigger-right {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--font-size-secondary);
  color: var(--text-regular);
}

.collapse-arrow {
  display: inline-flex;
  transition: transform 0.25s ease;
  color: var(--text-secondary);

  &.open {
    transform: rotate(90deg);
  }
}

.collapse-body {
  max-height: 0;
  overflow: hidden;
  transition: max-height 0.35s ease;

  &.open {
    max-height: 1200px;
  }
}

.collapse-inner {
  padding: 0 20px 20px;
}

// ── Offset ──
.offset-bar {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px;
  background: var(--warning-alpha);
  border: 1px solid var(--warning);
  border-radius: var(--radius-base);
  margin-bottom: 16px;
}

.balance-info {
  margin-left: auto;
  font-size: var(--font-size-small);
  color: var(--text-regular);

  strong {
    font-size: var(--font-size-base);
  }
}

// ── File grid (vouchers / invoices) ──
.file-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.file-col-title {
  font-size: var(--font-size-secondary);
  font-weight: var(--font-weight-semibold);
  color: var(--text-regular);
  margin-bottom: 12px;
}

.file-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  background: var(--bg-section);
  border: 1px solid var(--border-light);
  border-radius: var(--radius-base);
  margin-bottom: 10px;
}

.file-icon {
  width: 38px;
  height: 38px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;

  &.voucher-icon {
    background: var(--primary-alpha);
    color: $brand;
  }

  &.invoice-icon {
    background: var(--success-alpha);
    color: $success;
  }
}

.file-info {
  flex: 1;
  min-width: 0;
}

.file-name {
  font-size: var(--font-size-secondary);
  font-weight: var(--font-weight-medium);
  margin-bottom: 2px;
}

.file-meta {
  font-size: 11px;
  color: var(--text-secondary);
}

// ── Bottom bar ──
.bottom-bar {
  background: var(--bg-card);
  border: 1px solid var(--border-base);
  border-radius: var(--radius-lg);
  margin-top: 16px;
  padding: 12px 20px;
}

.bottom-bar-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.summary-group {
  display: flex;
  align-items: baseline;
  gap: 24px;
}

.summary-item {
  display: flex;
  align-items: baseline;
  gap: 6px;

  .s-label {
    font-size: 13px;
    color: var(--text-secondary);
  }

  .s-value {
    font-size: 18px;
    font-weight: 700;
    font-family: var(--font-family-number);
    letter-spacing: -0.02em;

    &.brand { color: var(--primary); }
    &.success { color: var(--success); }
    &.warning { color: var(--warning); }
  }
}

.action-group {
  display: flex;
  gap: 10px;
}

// ── Filter bar (dialog) ──
.filter-bar {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 16px;
}

// ── Dialog footer ──
.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.dialog-footer-info {
  font-size: var(--font-size-secondary);
  color: var(--text-regular);

  strong {
    color: $brand;
  }
}

// ── Responsive ──
@media (max-width: 1000px) {
  .form-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .file-grid {
    grid-template-columns: 1fr;
  }

  .summary-group {
    gap: 16px;
    flex-wrap: wrap;
  }

  .summary-item .s-value {
    font-size: 16px;
  }
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .form-item.span-2 {
    grid-column: span 1;
  }

  .bottom-bar-content {
    flex-direction: column;
    gap: 12px;
    align-items: stretch;
  }

  .summary-group {
    justify-content: space-between;
  }

  .action-group {
    justify-content: flex-end;
  }
}
</style>
