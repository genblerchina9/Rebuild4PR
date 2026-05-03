import { defineStore } from 'pinia'
import {
  getFloorDataByLayer,
  getAssetDetail,
  getLifecycleData,
  getFloorStatistics
} from '@/api/merchant/workbench'
import { getNegotiationPage } from '@/api/merchant/negotiation'
import { getIntentionPage } from '@/api/merchant/intention'
import { getContractPage } from '@/api/merchant/contract'
import { getShopPlacements } from '@/api/merchant/placement'
import { checkRunningProcess } from '@/api/workflow/instance'
import { getBuildingList } from '@/api/asset/building'
import { getFloorsByBuildingId } from '@/api/asset/floor'
import { LAYER_TYPES } from '@/config/merchantWorkbench'

/**
 * 招商工作台Store
 */
export const useMerchantWorkbenchStore = defineStore('merchantWorkbench', {
  state: () => ({
    // 楼栋楼层状态
    currentBuildingId: null,
    buildings: [],          // 楼栋列表
    floors: [],             // 当前楼栋的楼层列表

    // 当前状态
    currentFloorId: null,
    currentLayerType: LAYER_TYPES.PROGRESS, // 默认招商进度图层
    selectedAssetId: null,
    selectedAssetType: null,  // 当前选中资产的类型

    // 数据缓存（内存缓存，非Redis）
    floorAssets: [],        // 当前楼层资产列表（带layer_color）
    statistics: {},         // 图层颜色统计数据
    chartStatistics: null,  // 统计图表数据
    assetDetail: null,      // 当前选中资产详情
    lifecycleData: null,    // 生命周期数据
    intentionRecords: [],   // 当前铺位意向记录
    negotiationRecords: [], // 当前铺位最近洽谈记录
    contractRecords: [],    // 当前铺位合同记录
    placementRecords: [],   // 当前铺位正式落位记录
    pendingApprovals: [],   // 当前铺位进行中的审批

    // 筛选条件
    filters: {
      searchKeyword: '',    // 资产名称搜索
      businessType: '',     // 业态筛选
      progressStatus: '',   // 进度状态筛选
      assetType: ''         // 资产类型筛选
    },

    // UI状态
    loading: false,
    detailLoading: false,
    chartLoading: false,    // 统计图表加载状态
    chartsCollapsed: false, // 统计图表折叠状态
    fullscreen: false,
    viewMode: 'list'        // 'list' | 'canvas' 视图模式（默认列表）
  }),

  getters: {
    /**
     * 获取增强的资产列表（适配AssetVisual组件，应用筛选条件）
     */
    enhancedAssets: (state) => {
      // 先应用筛选条件
      let filteredAssets = state.floorAssets

      // 资产名称搜索
      if (state.filters.searchKeyword) {
        const keyword = state.filters.searchKeyword.toLowerCase()
        filteredAssets = filteredAssets.filter(asset =>
          (asset.name || '').toLowerCase().includes(keyword) ||
          (asset.code || '').toLowerCase().includes(keyword)
        )
      }

      // 业态筛选
      if (state.filters.businessType) {
        filteredAssets = filteredAssets.filter(asset =>
          asset.businessTypeCode === state.filters.businessType
        )
      }

      // 资产类型筛选
      if (state.filters.assetType) {
        filteredAssets = filteredAssets.filter(asset =>
          asset.assetType === state.filters.assetType
        )
      }

      // 进度状态筛选（招商进度独立于铺位状态）
      if (state.filters.progressStatus) {
        filteredAssets = filteredAssets.filter(asset => {
          const status = asset.progressStatus || asset.intentionStatus
          switch (state.filters.progressStatus) {
            case 'VACANT':
              return !status || status === 'VACANT'
            case 'NEGOTIATING':
              return status === 'NEGOTIATING' || (!asset.intentionStatus && asset.negotiationCount > 0)
            default:
              return status === state.filters.progressStatus
          }
        })
      }

      return filteredAssets.map(asset => {
        // 解析position数据（可能是JSON字符串或对象）
        let position = asset.positionData || asset.position
        if (typeof position === 'string') {
          try {
            position = JSON.parse(position)
          } catch (e) {
            console.warn('解析position失败:', e)
            position = null
          }
        }

        // 招商进度状态（优先后端计算值，前端 fallback）
        let progressStatus = asset.progressStatus
        if (!progressStatus) {
          const s = asset.status
          const is = asset.intentionStatus
          if (s === 'RENTED' || s === 'OPERATING') {
            progressStatus = 'ENTERED'
          } else if (is === 'CONVERTED') {
            progressStatus = 'SIGNED'
          } else if (is === 'ACTIVE') {
            progressStatus = 'ACTIVE'
          } else if (asset.negotiationCount > 0) {
            progressStatus = 'NEGOTIATING'
          } else if (s === 'RESERVED') {
            progressStatus = 'RESERVED'
          } else if (s === 'MAINTENANCE') {
            progressStatus = 'MAINTENANCE'
          } else {
            progressStatus = 'VACANT'
          }
        }

        return {
          ...asset,
          fill: asset.layerColor,  // 映射layerColor到fill属性
          id: asset.id.toString(), // 确保ID是字符串
          position: position,      // 确保position是对象
          assetType: asset.assetType || 'SHOP',
          code: asset.code || `SHOP-${asset.id}`, // 保留原始编码
          tooltip: asset.tooltip,  // 传递后端生成的tooltip
          progressStatus           // 招商进度状态
        }
      })
    },

    /**
     * 判断是否已选中资产
     */
    hasSelectedAsset: (state) => {
      return state.selectedAssetId !== null
    },

    /**
     * 获取当前图层的图例项
     */
    currentLegendItems: (state) => {
      if (!state.statistics || Object.keys(state.statistics).length === 0) {
        return []
      }

      return Object.entries(state.statistics).map(([color, count]) => ({
        color,
        count
      }))
    }
  },

  actions: {
    /**
     * 加载楼栋列表
     */
    async loadBuildings(orgId) {
      try {
        const params = {}
        if (orgId) {
          params.orgId = orgId
        }
        const response = await getBuildingList(params)
        this.buildings = response.data || []

        // 自动选择第一个楼栋
        if (this.buildings.length > 0 && !this.currentBuildingId) {
          await this.switchBuilding(this.buildings[0].id)
        }
      } catch (error) {
        console.error('[Store] 加载楼栋列表失败:', error)
        this.buildings = []
      }
    },

    /**
     * 加载楼层列表
     */
    async loadFloors(buildingId) {
      try {
        const response = await getFloorsByBuildingId(buildingId)
        this.floors = response.data || []
      } catch (error) {
        console.error('[Store] 加载楼层列表失败:', error)
        this.floors = []
      }
    },

    /**
     * 切换楼栋
     */
    async switchBuilding(buildingId) {
      this.currentBuildingId = buildingId
      this.clearSelection()
      await this.loadFloors(buildingId)
      // 自动选择第一个楼层
      if (this.floors.length > 0) {
        await this.switchFloor(this.floors[0].id)
      }
    },

    /**
     * 切换图层（核心方法）
     */
    async switchLayer(layerType) {
      console.log('[Store] 切换图层:', this.currentLayerType, '->', layerType)

      if (this.currentLayerType === layerType && this.floorAssets.length > 0) {
        console.log('[Store] 图层未改变且数据已存在，跳过加载')
        return
      }

      this.currentLayerType = layerType

      // 数据分析页签只需加载统计数据，不需加载楼层资产
      if (layerType === LAYER_TYPES.ANALYTICS) {
        await this.loadStatistics()
        return
      }

      await this.loadFloorAssets()
    },

    /**
     * 切换楼层
     */
    async switchFloor(floorId) {
      if (this.currentFloorId === floorId && this.floorAssets.length > 0) {
        console.log('楼层未改变且数据已存在，跳过加载')
        return
      }

      this.currentFloorId = floorId
      // 切换楼层时清空选中状态
      this.clearSelection()
      // 并行加载楼层数据和统计数据
      await Promise.all([
        this.loadFloorAssets(),
        this.loadStatistics()
      ])
    },

    /**
     * 加载楼层资产数据
     */
    async loadFloorAssets() {
      if (!this.currentFloorId) {
        console.warn('[Store] 未设置楼层ID，跳过加载')
        return
      }

      console.log('[Store] 开始加载楼层数据, floorId:', this.currentFloorId, 'layerType:', this.currentLayerType)
      this.loading = true
      try {
        const response = await getFloorDataByLayer(
          this.currentFloorId,
          this.currentLayerType
        )

        console.log('[Store] API响应:', response)
        console.log('[Store] response.data:', response.data)

        this.floorAssets = response.data?.assets || []
        this.statistics = response.data?.statistics || {}

        // 按资产类型统计
        const typeCount = {}
        this.floorAssets.forEach(a => {
          const t = a.assetType || 'UNKNOWN'
          typeCount[t] = (typeCount[t] || 0) + 1
        })
        console.log(`[Store] 加载楼层数据成功, 资产数: ${this.floorAssets.length}, 类型分布:`, typeCount)
        console.log('[Store] 统计数据:', this.statistics)
      } catch (error) {
        console.error('[Store] 加载楼层数据失败:', error)
        this.floorAssets = []
        this.statistics = {}
        throw error
      } finally {
        this.loading = false
      }
    },

    /**
     * 选中资产
     */
    async selectAsset(assetId, assetType) {
      if (this.selectedAssetId === assetId && this.assetDetail) {
        console.log('资产已选中且数据已存在，跳过加载')
        return
      }

      this.selectedAssetId = assetId
      this.selectedAssetType = assetType || 'SHOP'
      this.detailLoading = true

      try {
        // 非铺位资产（写字间/车位/共享空间/仓库/广告位）后端 getAssetDetail/getLifecycleData
        // 只查 asset_shop 表会报错，对这些类型跳过这两个接口调用
        const isShopType = assetType === 'SHOP'
        const requests = [
          isShopType ? getAssetDetail(assetId) : Promise.resolve(null),
          isShopType ? getLifecycleData(assetId) : Promise.resolve(null),
          getIntentionPage({ assetId, page: 1, size: 20 }),
          getNegotiationPage({ assetId, page: 1, size: 3 }),
          checkRunningProcess({ businessId: assetId }),
          getShopPlacements(assetId),
          getContractPage({ assetId, page: 1, size: 10 })
        ]
        const results = await Promise.allSettled(requests)

        this.assetDetail = isShopType
          ? (results[0].status === 'fulfilled' ? results[0].value.data : null)
          : null
        // 非铺位资产从楼层数据构建基本信息
        if (!this.assetDetail && !isShopType) {
          const floorAsset = this.floorAssets.find(a => String(a.id) === String(assetId))
          if (floorAsset) {
            this.assetDetail = {
              id: floorAsset.id,
              code: floorAsset.code,
              name: floorAsset.name,
              area: floorAsset.area,
              status: floorAsset.status
            }
          }
        }
        this.lifecycleData = isShopType
          ? (results[1].status === 'fulfilled' ? results[1].value.data : null)
          : null
        const allIntentions = results[2].status === 'fulfilled'
          ? (results[2].value.data?.records || results[2].value.data?.list || [])
          : []
        // 排除已取消和已过期的意向，保留 ACTIVE 和 CONVERTED
        this.intentionRecords = allIntentions.filter(
          item => !['CANCELLED', 'EXPIRED'].includes(item.intentionStatus)
        )
        this.negotiationRecords = results[3].status === 'fulfilled'
          ? (results[3].value.data?.records || results[3].value.data?.list || [])
          : []
        this.pendingApprovals = results[4].status === 'fulfilled' && results[4].value.data
          ? (Array.isArray(results[4].value.data) ? results[4].value.data : [results[4].value.data])
          : []
        this.placementRecords = results[5].status === 'fulfilled'
          ? (Array.isArray(results[5].value.data) ? results[5].value.data : [])
          : []
        // 合同记录（排除草稿，按时间倒序已由后端排序）
        const allContracts = results[6].status === 'fulfilled'
          ? (results[6].value.data?.records || results[6].value.data?.list || [])
          : []
        this.contractRecords = allContracts.filter(
          item => item.contractStatus !== 'DRAFT'
        )

        // 非铺位资产无生命周期数据时，前端构建生命周期
        if (!this.lifecycleData && !isShopType) {
          const hasNegotiation = this.negotiationRecords.length > 0
          const hasIntention = this.intentionRecords.length > 0
          const hasContract = this.contractRecords.length > 0
          const hasPlacement = this.placementRecords.some(r => r.isFormal === 1)
          const hasPolicy = !!this.assetDetail?.policyId
          const hasBusinessType = !!this.assetDetail?.businessTypeId

          if (assetType === 'OFFICE_SPACE') {
            // 写字间：完整6阶段生命周期（与铺位一致）
            const stages = [
              { stageKey: 'BUSINESS_PLAN', stageName: '业态规划', stageDescription: '规划业态和品牌落位' },
              { stageKey: 'POLICY_SETTING', stageName: '招商政策', stageDescription: '制定招商政策' },
              { stageKey: 'NEGOTIATION', stageName: '招商洽谈', stageDescription: '与商户进行招商洽谈' },
              { stageKey: 'INTENTION', stageName: '招商意向', stageDescription: '达成招商意向' },
              { stageKey: 'FORMAL_PLACEMENT', stageName: '正式落位', stageDescription: '商户正式落位' },
              { stageKey: 'CONTRACT_SIGNED', stageName: '正式签约', stageDescription: '签署正式合同' }
            ]
            let currentStage = 'BUSINESS_PLAN'
            if (hasContract) currentStage = 'CONTRACT_SIGNED'
            else if (hasPlacement) currentStage = 'FORMAL_PLACEMENT'
            else if (hasIntention) currentStage = 'INTENTION'
            else if (hasNegotiation) currentStage = 'NEGOTIATION'
            else if (hasPolicy) currentStage = 'POLICY_SETTING'
            else if (hasBusinessType) currentStage = 'BUSINESS_PLAN'
            const stageOrder = stages.map(s => s.stageKey)
            const currentIdx = stageOrder.indexOf(currentStage)
            this.lifecycleData = {
              currentStage,
              stages: stages.map((s, i) => ({
                ...s,
                status: i < currentIdx ? 'COMPLETED' : (i === currentIdx ? 'IN_PROGRESS' : 'PENDING')
              }))
            }
          } else {
            // 其他非铺位资产：仅洽谈/意向/签约3阶段
            let currentStage = 'NEGOTIATION'
            if (hasContract) currentStage = 'CONTRACT_SIGNED'
            else if (hasIntention) currentStage = 'INTENTION'
            else if (hasNegotiation) currentStage = 'NEGOTIATION'
            const restrictedStages = [
              { stageKey: 'NEGOTIATION', stageName: '招商洽谈', stageDescription: '与商户进行招商洽谈' },
              { stageKey: 'INTENTION', stageName: '招商意向', stageDescription: '达成招商意向' },
              { stageKey: 'CONTRACT_SIGNED', stageName: '正式签约', stageDescription: '签署正式合同' }
            ]
            const stageOrder = restrictedStages.map(s => s.stageKey)
            const currentIdx = stageOrder.indexOf(currentStage)
            this.lifecycleData = {
              currentStage,
              stages: restrictedStages.map((s, i) => ({
                ...s,
                status: i < currentIdx ? 'COMPLETED' : (i === currentIdx ? 'IN_PROGRESS' : 'PENDING')
              }))
            }
          }
        }

        console.log('加载资产详情成功, assetId:', assetId)
      } catch (error) {
        console.error('加载资产详情失败:', error)
        this.assetDetail = null
        this.lifecycleData = null
        this.intentionRecords = []
        this.negotiationRecords = []
        this.placementRecords = []
        this.pendingApprovals = []
        throw error
      } finally {
        this.detailLoading = false
      }
    },

    /**
     * 清空选中状态
     */
    clearSelection() {
      this.selectedAssetId = null
      this.selectedAssetType = null
      this.assetDetail = null
      this.lifecycleData = null
      this.intentionRecords = []
      this.negotiationRecords = []
      this.contractRecords = []
      this.placementRecords = []
      this.pendingApprovals = []
    },

    /**
     * 加载统计图表数据
     */
    async loadStatistics() {
      if (!this.currentFloorId) {
        console.warn('[Store] 未设置楼层ID，跳过加载统计数据')
        return
      }

      console.log('[Store] 开始加载统计数据, floorId:', this.currentFloorId)
      this.chartLoading = true
      try {
        const response = await getFloorStatistics(this.currentFloorId)
        this.chartStatistics = response.data
        console.log('[Store] 加载统计数据成功:', this.chartStatistics)
      } catch (error) {
        console.error('[Store] 加载统计数据失败:', error)
        this.chartStatistics = null
      } finally {
        this.chartLoading = false
      }
    },

    /**
     * 切换统计图表折叠状态
     */
    toggleChartsCollapsed() {
      this.chartsCollapsed = !this.chartsCollapsed
    },

    /**
     * 设置视图模式（列表/画布）
     */
    setViewMode(mode) {
      this.viewMode = mode
    },

    /**
     * 设置筛选条件
     */
    setFilter(filterName, value) {
      if (this.filters.hasOwnProperty(filterName)) {
        this.filters[filterName] = value
        console.log('[Store] 设置筛选条件:', filterName, '=', value)
      }
    },

    /**
     * 清空所有筛选条件
     */
    clearFilters() {
      this.filters = {
        searchKeyword: '',
        businessType: '',
        progressStatus: '',
        assetType: ''
      }
      console.log('[Store] 清空筛选条件')
    },

    /**
     * 刷新当前数据
     */
    async refresh() {
      console.log('刷新工作台数据')
      await this.loadFloorAssets()
      await this.loadStatistics()

      // 如果有选中的资产，强制刷新详情（清空 assetDetail 以绕过缓存）
      if (this.selectedAssetId) {
        const assetId = this.selectedAssetId
        this.assetDetail = null
        await this.selectAsset(assetId)
      }
    },

    /**
     * 切换全屏状态
     */
    toggleFullscreen() {
      this.fullscreen = !this.fullscreen
    },

    /**
     * 重置状态
     */
    reset() {
      this.currentBuildingId = null
      this.buildings = []
      this.floors = []
      this.currentFloorId = null
      this.currentLayerType = LAYER_TYPES.PROGRESS
      this.selectedAssetId = null
      this.selectedAssetType = null
      this.floorAssets = []
      this.statistics = {}
      this.chartStatistics = null
      this.assetDetail = null
      this.lifecycleData = null
      this.intentionRecords = []
      this.negotiationRecords = []
      this.placementRecords = []
      this.pendingApprovals = []
      this.filters = {
        searchKeyword: '',
        businessType: '',
        progressStatus: '',
        assetType: ''
      }
      this.loading = false
      this.detailLoading = false
      this.chartLoading = false
      this.chartsCollapsed = false
      this.fullscreen = false
      this.viewMode = 'list'
    }
  }
})
