// 简单的HTTP请求实现 - 修复CORS问题
const http = {
  request: async (method, url, options = {}) => {
    const { data, params, ...fetchOptions } = options
    const upperMethod = method.toUpperCase()

    // 根据请求方法优化headers配置 - 避免CORS预检
    const headers = {}

    // 只有需要请求体的方法才设置Content-Type
    if (['POST', 'PUT', 'PATCH'].includes(upperMethod) && data) {
      headers['Content-Type'] = 'application/json'
    }

    // 添加认证头和其他必要的头部 - 避免CORS问题
    // 对于GET请求，使用最简化的头部配置以避免CORS预检
    if (upperMethod === 'GET') {
      // GET请求只保留必要的头部，不设置任何可能触发CORS的头部
      // 暂时不设置Authorization等头部，看是否能解决CORS问题
      console.log('🔧 使用简化头部配置（GET请求）')
    } else {
      // 非GET请求才添加完整的头部配置
      if (DEFAULT_AXIOS_CONFIG.headers.Authorization) {
        headers['Authorization'] = DEFAULT_AXIOS_CONFIG.headers.Authorization
      }
      if (DEFAULT_AXIOS_CONFIG.headers.Accept) {
        headers['Accept'] = DEFAULT_AXIOS_CONFIG.headers.Accept
      }
      if (DEFAULT_AXIOS_CONFIG.headers['Accept-Language']) {
        headers['Accept-Language'] = DEFAULT_AXIOS_CONFIG.headers['Accept-Language']
      }
    }

    // 对于GET请求，完全忽略传入的headers以避免CORS
    const finalHeaders = upperMethod === 'GET' ? headers : { ...headers, ...fetchOptions.headers }

    const config = {
      method: upperMethod,
      headers: finalHeaders,
      ...fetchOptions
    }

    // 处理GET请求的查询参数
    let requestUrl = url
    if (params && ['GET'].includes(config.method)) {
      const searchParams = new URLSearchParams()
      Object.keys(params).forEach(key => {
        if (params[key] !== null && params[key] !== undefined && params[key] !== '') {
          searchParams.append(key, params[key])
        }
      })
      const queryString = searchParams.toString()
      if (queryString) {
        requestUrl += (url.includes('?') ? '&' : '?') + queryString
      }
    }

    // 处理POST请求的数据
    if (data && ['POST', 'PUT', 'PATCH'].includes(config.method)) {
      config.body = JSON.stringify(data)
    }

    console.log(`🌐 HTTP请求: ${config.method} ${requestUrl}`)
    console.log(`🔧 请求头部:`, config.headers)

    try {
      const response = await fetch(requestUrl, config)
      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`)
      }
      return await response.json()
    } catch (error) {
      // 如果是CORS错误，尝试更简化的请求
      if (error.message.includes('CORS') || error.message.includes('Failed to fetch')) {
        console.warn('🔄 检测到CORS错误，尝试简化请求...')

        // 对于GET请求，尝试完全不带headers的请求
        if (upperMethod === 'GET') {
          const simpleConfig = {
            method: upperMethod,
            headers: {} // 完全空的headers
          }

          console.log(`🔄 重试简化请求: ${simpleConfig.method} ${requestUrl}`)

          const retryResponse = await fetch(requestUrl, simpleConfig)
          if (!retryResponse.ok) {
            throw new Error(`HTTP error! status: ${retryResponse.status}`)
          }
          return await retryResponse.json()
        }
      }

      // 如果不是CORS错误或重试失败，直接抛出原错误
      throw error
    }
  }
}

import { appConfig } from '@/config/appConfig'
import {
  API_BASE_URL,
  ERP_API_BASE_URL,
  MAIN_API_BASE_URL,
  SECURITY_API_BASE_URL,
  ASSET_API_BASE_URL,
  MARKET_API_BASE_URL,
  DEFAULT_AXIOS_CONFIG
} from "@/config/api"
import {
  mockContractList,
  mockDeptList,
  mockProjectList,
  mockSellDeptList,
  mockCompanyList,
  mockBrandInfo,
  mockBusinessInfo,
  mockCategoryInfo,
  mockShopInfo,
  mockStoreInfo,
  mockEquityData,
  mockDepositData,
  mockChargeItemData,
  mockPaymentData,
  mockFreeRentPeriods,
  mockSpecialClauses,
  mockAttachments,
  mockAgreementData,
  mockSkuList,
  mockShopInfoList,
  mockUnitInfos,
  mockBrandInfos,
  mockFormatInfos
} from './mockData'

// 模拟API延迟
const mockDelay = (ms = 800) => new Promise(resolve => setTimeout(resolve, ms))

// 获取CORS优化的headers配置
const getCorsOptimizedHeaders = (method = 'GET') => {
  if (method.toUpperCase() === 'GET') {
    // GET请求使用最简化的headers避免CORS预检
    // 但仍可能需要认证，如果CORS配置得当的话
    return {
      // 'Authorization': DEFAULT_AXIOS_CONFIG.headers.Authorization // 暂时注释掉
    }
  } else {
    // 非GET请求使用完整的headers
    return DEFAULT_AXIOS_CONFIG.headers
  }
}

// 为了快速解决问题，我们暂时覆盖DEFAULT_AXIOS_CONFIG中的headers
// 只在GET请求时移除Content-Type
const CORS_SAFE_HEADERS = {
  'Authorization': DEFAULT_AXIOS_CONFIG.headers.Authorization,
  'Accept': DEFAULT_AXIOS_CONFIG.headers.Accept,
  'Accept-Language': DEFAULT_AXIOS_CONFIG.headers['Accept-Language']
  // 注意：不包含Content-Type
}

// 参考老项目的数据处理辅助函数
const processApiResponse = (response, dataProcessor = null) => {
  if (!response.Success) {
    return {
      success: false,
      data: null,
      message: response.Message || '请求失败'
    }
  }

  const total = parseInt(response.Data2) || 0
  if (total === 0) {
    return {
      success: true,
      data: [],
      message: '暂无数据',
      isEmpty: true
    }
  }

  try {
    const rawData = response.Data1 ? JSON.parse(response.Data1) : []
    const processedData = dataProcessor ? dataProcessor(rawData) : rawData

    return {
      success: true,
      data: processedData,
      total: total,
      message: '获取成功'
    }
  } catch (error) {
    console.error('数据解析失败:', error)
    return {
      success: false,
      data: null,
      message: '数据解析失败'
    }
  }
}

// 状态名称映射
const getStatusNameById = (status) => {
  const statusMap = {
    0: '未审核',
    1: '待启动',
    2: '试销',
    3: '正常',
    4: '到期',
    5: '终止',
    6: '清退',
    7: '审批中'
  }
  return statusMap[status] || '未知'
}

// 租赁合同API服务
export const leaseContractApi = {
  // 获取合同列表
  async getContractList(params) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取合同列表', params)
      await mockDelay()

      // 模拟分页和筛选
      let filteredData = [...mockContractList]

      // 模拟筛选逻辑
      if (params.CONT_NO) {
        filteredData = filteredData.filter(item =>
          item.CONT_NO.includes(params.CONT_NO)
        )
      }
      if (params.SUPPLIER_NAME) {
        filteredData = filteredData.filter(item =>
          item.SUPPLIER_NAME.includes(params.SUPPLIER_NAME)
        )
      }
      if (params.STATUS) {
        filteredData = filteredData.filter(item =>
          item.STATUS.toString() === params.STATUS
        )
      }

      // 模拟分页
      const pageIndex = params.pageIndex || 1
      const pageSize = params.pageSize || 20
      const start = (pageIndex - 1) * pageSize
      const end = start + pageSize

      return {
        code: 200,
        data: {
          list: filteredData.slice(start, end),
          total: filteredData.length,
          pageIndex,
          pageSize
        },
        message: '查询成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取合同列表', params)

      // 构建查询条件对象，参考老项目SearchContract的实现
      const condition = {
        USER_ID: '2',
        STATUSS: '0,1,3,5,4,6,7',
        TYPE: 1,
        conType: 0,
        CONT_TYPE: 0,
        MARK_JOINT_RENT: 0
      }

      // 参考老项目的条件处理方式 - 只添加有值的搜索条件
      Object.keys(params).forEach(key => {
        if (params[key] !== null && params[key] !== undefined && params[key] !== '') {
          // 特殊字段映射
          switch (key) {
            case 'CONT_NO':
              condition.CONT_NO = params[key]
              break
            case 'SUPPLIER_NAME':
              condition.SUPPLIER_NAME = params[key]
              break
            case 'OU_ID_PUR':
              condition.OU_ID_PUR = params[key]
              break
            case 'CHANNEL_ID':
              condition.CHANNEL_ID = params[key]
              break
            case 'OU_ID_SELL':
              condition.OU_ID_SELL = params[key]
              break
            case 'STATUS':
              condition.STATUS = params[key]
              break
            case 'Cont_Start1':
              condition.Cont_Start1 = params[key]
              break
            case 'Cont_End1':
              condition.Cont_End1 = params[key]
              break
            case 'BrandID':
              condition.BrandID = params[key]
              break
            case 'CommoCode':
              condition.CommoCode = params[key]
              break
            case 'Ori_Cont_No':
              condition.Ori_Cont_No = params[key]
              break
            case 'Input_Perid':
              condition.Input_Perid = params[key]
              break
            case 'INPUT_DATE_S':
              condition.INPUT_DATE_S = params[key]
              break
            case 'INPUT_DATE_E':
              condition.INPUT_DATE_E = params[key]
              break
            case 'Audit_Perid':
              condition.Audit_Perid = params[key]
              break
            case 'ACCOUNT_METH':
              condition.ACCOUNT_METH = params[key]
              break
          }
        }
      })

      const response = await http.request('GET', `${ERP_API_BASE_URL}/LeaseContract/GetCont_Info`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: {
          page: params.pageIndex || 1,
          rows: params.pageSize || 20,
          condition: JSON.stringify(condition)
        }
      })

      // 适配真实接口的响应格式 - 参考老项目处理方式
      if (response.Success) {
        const total = parseInt(response.Data2) || 0

        // 参考老项目：检查是否有数据
        if (total > 0) {
          const data = JSON.parse(response.Data1)

          // 格式化数据
          const list = data.map(item => ({
            ...item,
            STATUS_NAME: getStatusNameById(item.STATUS),
            // 格式化日期显示
            CONT_START: item.CONT_START ? item.CONT_START.split(' ')[0] : '',
            CONT_END: item.CONT_END ? item.CONT_END.split(' ')[0] : ''
          }))

          return {
            code: 200,
            data: {
              list,
              total,
              pageIndex: params.pageIndex || 1,
              pageSize: params.pageSize || 20
            },
            message: '查询成功'
          }
        } else {
          // 参考老项目：无数据时的处理
          console.warn('🔸 合同查询无数据')
          return {
            code: 200,
            data: { list: [], total: 0 },
            message: '查询无数据'
          }
        }
      } else {
        return {
          code: 500,
          data: { list: [], total: 0 },
          message: response.Message || '查询失败'
        }
      }
    }
  },

  // 获取合同详情
  async getContractDetail(id) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取合同详情', id)
      await mockDelay()

      const contract = mockContractList.find(item => item.id.toString() === id.toString())
      if (contract) {
        return {
          code: 200,
          data: {
            ...contract,
            shopInfoList: mockShopInfoList,
            unitInfos: mockUnitInfos,
            brandInfos: mockBrandInfos,
            formatInfos: mockFormatInfos,
            equityData: mockEquityData,
            depositData: mockDepositData,
            chargeItemData: mockChargeItemData,
            paymentData: mockPaymentData,
            freeRentPeriods: mockFreeRentPeriods,
            specialClauses: mockSpecialClauses,
            attachments: mockAttachments,
            agreementData: mockAgreementData,
            skuList: mockSkuList
          },
          message: '获取成功'
        }
      } else {
        return {
          code: 404,
          data: null,
          message: '合同不存在'
        }
      }
    } else {
      console.log('🌐 使用真实接口 - 获取合同详情', id)
      const response = await http.request('GET', `${ASSET_API_BASE_URL}/LeaseContract/GetData`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: {
          ijoint: 0,
          cont_No: id,
          sCont_Type: 0
        }
      })

      // 适配真实接口的响应格式，参照备份文件的完整映射
      if (response.Success) {
        const data = JSON.parse(response.Data1)
        if (data.dt && data.dt.length > 0) {
          const contractData = data.dt[0]

          // 格式化日期字段，移除时间部分
          if (contractData.CONT_START) {
            contractData.CONT_START = contractData.CONT_START.split(' ')[0]
          }
          if (contractData.CONT_END) {
            contractData.CONT_END = contractData.CONT_END.split(' ')[0]
          }
          if (contractData.RENOVATION_PERIOD_START) {
            contractData.RENOVATION_PERIOD_START = contractData.RENOVATION_PERIOD_START.split(' ')[0]
          }
          if (contractData.RENOVATION_PERIOD_END) {
            contractData.RENOVATION_PERIOD_END = contractData.RENOVATION_PERIOD_END.split(' ')[0]
          }
          if (contractData.OPENING_DATE) {
            contractData.OPENING_DATE = contractData.OPENING_DATE.split(' ')[0]
          }
          if (contractData.DELIVERY_DATE) {
            contractData.DELIVERY_DATE = contractData.DELIVERY_DATE.split(' ')[0]
          }

          // 确保分解规则字段的值为字符串类型
          if (contractData.RENT_DECO_RULE !== undefined && contractData.RENT_DECO_RULE !== null) {
            contractData.RENT_DECO_RULE = String(contractData.RENT_DECO_RULE)
          }
          if (contractData.IMF_DECO_RULE !== undefined && contractData.IMF_DECO_RULE !== null) {
            contractData.IMF_DECO_RULE = String(contractData.IMF_DECO_RULE)
          }

          // 计算商铺面积（从铺位信息汇总）
          let shopInfoList = []
          if (data.dt19 && data.dt19.length > 0) {
            shopInfoList = [...data.dt19]
            if (data.dt18 && data.dt18.length > 0) {
              // 计算总面积
              let totalArea = 0
              for (const unit of data.dt18) {
                if (unit.USE_AREA) {
                  totalArea += parseFloat(unit.USE_AREA)
                }
              }
              if (shopInfoList[0]) {
                shopInfoList[0].SHOP_AREA = parseFloat(totalArea).toFixed(2)
                // 设置商铺代码（从第一个铺位代码带出）
                if (data.dt18[0] && data.dt18[0].CODE) {
                  shopInfoList[0].SHOP_CODE = data.dt18[0].CODE
                }
              }
            }
          }

          // 调试：输出原始数据以便分析字段
          console.log('📋 API原始响应数据分析:', {
            contractData字段数量: Object.keys(contractData).length,
            关键字段值: {
              签约公司: {
                COMPANY_NAME: contractData.COMPANY_NAME,
                SIGN_COMPANY_NAME: contractData.SIGN_COMPANY_NAME,
                最终值: contractData.SIGN_COMPANY_NAME || contractData.COMPANY_NAME
              },
              招商人员: {
                PUR_PERN: contractData.PUR_PERN,
                PUR_PERN_NAME: contractData.PUR_PERN_NAME
              },
              合同员: {
                CONT_PERN: contractData.CONT_PERN,
                CONT_PERID: contractData.CONT_PERID,
                CONT_PERN_NAME: contractData.CONT_PERN_NAME,
                INPUT_PERN: contractData.INPUT_PERN,
                最终值: contractData.INPUT_PERN
              },
              部门信息: {
                OU_ID_PUR: contractData.OU_ID_PUR,
                OU_NAME: contractData.OU_NAME,
                OU_ID_SELL: contractData.OU_ID_SELL,
                SELL_NAME: contractData.SELL_NAME
              },
              面积信息: {
                SHOP_TYPE: contractData.SHOP_TYPE,
                LEASE_AREA: contractData.LEASE_AREA,
                PM_AREA: contractData.PM_AREA
              }
            },
            子表数据: {
              'dt1(品牌)': data.dt1?.length || 0,
              'dt2(业态)': data.dt2?.length || 0,
              'dt18(铺位)': data.dt18?.length || 0,
              'dt19(商铺)': data.dt19?.length || 0,
              'dt20(商品码)': data.dt20?.length || 0
            }
          })

          // 直接使用API返回的原始字段，不做复杂映射
          const finalData = {
            ...contractData,

            // 基本信息相关
            shopInfoList: shopInfoList, // 商铺信息列表

            // 结算信息相关 (参照备份文件的完整映射)
            timeSegments: data.dt3 || [], // LCont_Time 时间段
            rentStandards: data.dt5 || [], // LCont_Daily_Rent 日租金标准
            rentGroups: data.dt6 || [], // LCont_Settle_Rate_Group 结算比例分组
            rentRates: data.dt7 || [], // LCont_Settle_Rate 结算比例
            rentDecomposition: data.dt8 || [], // LCont_Rent_Sub 租金分解数据

            // 服务管理费相关
            serviceStandards: data.dt24 || [], // LCont_IMF 服务管理费标准
            serviceDecomposition: data.dt25 || [], // LCont_IMF_Sub 服务管理费分解
            serviceGroups: data.dt26 || [], // LCont_Settle_Rate_Group_IMF 服务管理费分组
            serviceRates: data.dt27 || [], // LCont_Settle_Rate_IMF 服务管理费比例

            // 物业费相关
            propertyStandards: data.dt9 || [], // LCont_PMF 物业费标准
            propertyDecomposition: data.dt10 || [], // LCont_PMF_Sub 物业费分解
            propertyGroups: data.dt29 || [], // LCont_Settle_Rate_Group_PMF 物业费分组
            propertyRates: data.dt30 || [], // LCont_Settle_Rate_PMF 物业费比例

            // 收费信息相关
            equityData: data.dt11 || [], // LCont_Charge_Item 收费项目
            depositData: data.dt12 || [], // LCont_Payment 支付方式收费项目
            chargeItemData: data.dt13 || [], // 其他收费相关数据
            paymentData: data.dt14 || [], // 其他支付相关数据

            // 其他信息
            freeRentPeriods: data.dt23 || [], // LCont_LeaseDate 免租时间段
            specialClauses: data.dt32 || [], // LCont_Charge_Sub 特殊条款
            attachments: data.dt22 || [], // LFile 附件
            agreementData: {
              penaltyRate: contractData.PENALTY_RATE || '',
              terminationDays: contractData.TERMINATION_DAYS || '',
              renewalPriority: contractData.RENEWAL_PRIORITY || '',
              sublettingRight: contractData.SUBLETTING_RIGHT || '',
              remark: contractData.AGREEMENT_REMARK || ''
            },

            // 品牌业态相关
            brandInfos: data.dt1 || [], // LCont_Brand 品牌信息
            formatInfos: data.dt2 || [], // LCont_Category 业态信息
            categoryInfos: data.dt33 || [], // LCont_CategoryInfo 商品分类信息

            // 铺位相关
            unitInfos: data.dt18 || [], // LUnit 铺位信息

            // 人员相关
            peopleList: data.dt28 || [], // LPeople 人员信息

            // 商品销售码
            skuList: data.dt20 || [], // LSkus 商品销售码

            // OA相关
            oaDetailInfo: data.dt31 || [] // OA详情信息
          }

          return {
            code: 200,
            data: finalData,
            message: '获取成功'
          }
        } else {
          return {
            code: 404,
            data: null,
            message: '合同不存在'
          }
        }
      } else {
        return {
          code: 500,
          data: null,
          message: response.ErrorMessage || '获取失败'
        }
      }
    }
  },

  // 保存合同
  async saveContract(data) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 保存合同', data)
      await mockDelay()

      return {
        code: 200,
        data: {
          id: data.id || Date.now(),
          CONT_NO: data.CONT_NO || `HT${Date.now()}`
        },
        message: '保存成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 保存合同', data)
      const url = data.id ? `${ERP_API_BASE_URL}/LeaseContract/UpdateCont` : `${ERP_API_BASE_URL}/LeaseContract/InsertCont`
      return await http.request('POST', url, {
        data,
        headers: DEFAULT_AXIOS_CONFIG.headers
      })
    }
  },

  // 删除合同
  async deleteContract(id) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 删除合同', id)
      await mockDelay()

      return {
        code: 200,
        data: null,
        message: '删除成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 删除合同', id)
      return await http.request('GET', `${ERP_API_BASE_URL}/LeaseContract/Delete_MulTable_Cont`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: { id }
      })
    }
  },

  // 审核合同
  async auditContract(id, auditData) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 审核合同', id, auditData)
      await mockDelay()

      return {
        code: 200,
        data: null,
        message: '审核成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 审核合同', id, auditData)
      return await http.request('POST', `${ERP_API_BASE_URL}/LeaseContract/AuditContract`, {
        data: { id, ...auditData },
        headers: DEFAULT_AXIOS_CONFIG.headers
      })
    }
  },

  // 启动合同
  async executeContract(id) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 启动合同', id)
      await mockDelay()

      return {
        code: 200,
        data: null,
        message: '启动成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 启动合同', id)
      return await http.request('POST', `${ERP_API_BASE_URL}/LeaseContract/ExecuteContract`, {
        data: { id },
        headers: DEFAULT_AXIOS_CONFIG.headers
      })
    }
  },

  // 终止合同
  async terminateContract(id, terminateData) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 终止合同', id, terminateData)
      await mockDelay()

      return {
        code: 200,
        data: null,
        message: '终止成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 终止合同', id, terminateData)
      return await http.request('POST', `${ERP_API_BASE_URL}/LeaseContract/TerminateContract`, {
        data: { id, ...terminateData },
        headers: DEFAULT_AXIOS_CONFIG.headers
      })
    }
  },

  // 获取租金规则
  async getRentRules() {
    try {
      const url = `${ERP_API_BASE_URL.replace(/\/$/, '')}/LeaseContract/GetRentRul`
      const response = await http.request('GET', url)
      console.log('租金规则API响应:', response)
      console.log('请求URL:', url)

      // 处理老项目API的响应格式
      if (response.Success) {
        const data = response.Data1 ? JSON.parse(response.Data1) : []
        return {
          code: 200,
          data: data,
          message: '获取成功'
        }
      } else {
        return {
          code: 500,
          data: [],
          message: response.Message || '获取租金规则失败'
        }
      }
    } catch (error) {
      console.error('获取租金规则失败:', error)
      return {
        code: 500,
        data: [],
        message: '获取租金规则失败'
      }
    }
  },

  // 获取权益物类型
  async getBenefitTypes() {
    try {
      const url = `${MARKET_API_BASE_URL.replace(/\/$/, '')}/BenefitType/GetAll`
      const response = await http.request('GET', url)
      console.log('权益物类型API响应:', response)
      console.log('请求URL:', url)

      // 直接返回响应数据，因为老项目的BenefitType/GetAll接口直接返回数组
      return {
        code: 200,
        data: Array.isArray(response) ? response : [],
        message: '获取成功'
      }
    } catch (error) {
      console.error('获取权益物类型失败:', error)
      return {
        code: 500,
        data: [],
        message: '获取权益物类型失败'
      }
    }
  },

  // 获取保证金项目
  async getDepositItems() {
    try {
      // 确保URL格式正确，避免双斜杠
      const url = `${ERP_API_BASE_URL.replace(/\/$/, '')}/Charging_Item/FindWithPager`
      const response = await http.request('GET', url, {
        params: {
          page: 1,
          rows: 10,
          CHARGE_ITEM_CATEGORY: 0,
          CustomedCondition: ""
        }
      })
      console.log('保证金项目API响应:', response)
      console.log('请求URL:', url)

      // 处理可能是字符串的响应
      let data = response
      if (typeof response === 'string') {
        try {
          console.log('🔧 解析JSON字符串响应')
          data = JSON.parse(response)
        } catch (e) {
          console.error('❌ 解析保证金项目JSON失败:', e)
          return {
            code: 500,
            data: [],
            message: '数据解析失败'
          }
        }
      }

      // 根据您提供的接口示例，响应格式是 {total, rows}
      if (data && data.rows) {
        console.log('🔧 保证金项目数据处理成功，数量:', data.rows.length)
        console.log('🔧 保证金项目示例数据:', data.rows[0])
        return {
          code: 200,
          data: data.rows,
          message: '获取成功'
        }
      } else {
        console.log('🔧 保证金项目响应结构:', {
          hasResponse: !!data,
          hasRows: data && data.rows !== undefined,
          responseKeys: data ? Object.keys(data) : null,
          responseType: typeof response,
          sampleData: data
        })
        return {
          code: 200,
          data: [],
          message: '暂无保证金项目数据'
        }
      }
    } catch (error) {
      console.error('获取保证金项目失败:', error)
      return {
        code: 500,
        data: [],
        message: '获取保证金项目失败'
      }
    }
  },

  // 获取收费分摊类型
  async getChargingAllocTypes() {
    try {
      // 确保URL格式正确，避免双斜杠
      const url = `${ERP_API_BASE_URL.replace(/\/$/, '')}/ChargingAllocationType/FindWithpager`
      const response = await http.request('GET', url, {
        params: {
          page: 1,
          rows: 10000
        }
      })
      console.log('收费分摊类型API响应:', response)
      console.log('请求URL:', url)

      // 处理响应数据，可能是字符串需要解析
      let data = response
      if (typeof response === 'string') {
        try {
          data = JSON.parse(response)
        } catch (e) {
          console.error('解析收费分摊类型数据失败:', e)
          return {
            code: 500,
            data: [],
            message: '数据解析失败'
          }
        }
      }

      if (data && data.rows) {
        return {
          code: 200,
          data: data.rows,
          message: '获取成功'
        }
      } else {
        console.warn('收费分摊类型API响应格式异常:', data)
        return {
          code: 500,
          data: [],
          message: '收费分摊类型数据格式异常'
        }
      }
    } catch (error) {
      console.error('获取收费分摊类型失败:', error)
      return {
        code: 500,
        data: [],
        message: '获取收费分摊类型失败'
      }
    }
  }
}

// 基础数据API服务
export const baseDataApi = {
  // 获取部门列表
  async getDeptList() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取部门列表')
      await mockDelay()
      return {
        code: 200,
        data: mockDeptList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取部门列表')
      try {
        const response = await http.request('GET', `${ASSET_API_BASE_URL}/Project/GetAllProByUser`, {
          headers: DEFAULT_AXIOS_CONFIG.headers,
          params: {
            userID: '1',
            pageIndex: 1,
            pageSize: 1000
          }
        })

        // 适配真实接口的响应格式 - 参考老项目处理方式
        if (response.Success) {
          // 参考老项目：检查Data1是否有数据
          const data = response.Data1 ? JSON.parse(response.Data1) : []
          if (data && data.length > 0) {
            return {
              code: 200,
              data: data,
              message: '获取成功'
            }
          } else {
            // 参考老项目：无数据时的友好提示
            console.warn('🔸 部门数据为空')
            return {
              code: 200,
              data: [],
              message: '暂无部门数据'
            }
          }
        } else {
          console.warn('🔸 部门接口返回失败:', response.Message)
          return {
            code: 500,
            data: [],
            message: response.Message || '获取失败'
          }
        }
      } catch (error) {
        console.error('❌ 部门接口请求异常:', error)
        // 参考老项目的处理方式，服务器异常时返回友好的错误信息
        return {
          code: 500,
          data: [],
          message: `接口请求失败: ${error.message || '网络错误'}`
        }
      }
    }
  },

  // 获取项目列表
  async getProjectList() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取项目列表')
      await mockDelay()
      return {
        code: 200,
        data: mockProjectList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取项目列表')
      try {
        const response = await http.request('GET', `${ASSET_API_BASE_URL}/Project/GetAllProByUser`, {
          headers: DEFAULT_AXIOS_CONFIG.headers,
          params: {
            pid: '',
            userid: 2,
            loginid: 1
          }
        })

        // 适配真实接口的响应格式
        if (response.Success) {
          const projectData = JSON.parse(response.Data1)
          const formattedData = projectData.map(item => ({
            ID: item.ID,
            NAME: item.PRO_NAME
          }))
          return {
            code: 200,
            data: formattedData,
            message: '获取成功'
          }
        } else {
          console.warn('🔸 项目接口返回失败:', response.Message)
          return {
            code: 500,
            data: [],
            message: response.Message || '获取失败'
          }
        }
      } catch (error) {
        console.error('❌ 项目接口请求异常:', error)
        return {
          code: 500,
          data: [],
          message: `接口请求失败: ${error.message || '网络错误'}`
        }
      }
    }
  },

  // 获取销售部门列表
  async getSellDeptList() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取销售部门列表')
      await mockDelay()
      return {
        code: 200,
        data: mockSellDeptList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取销售部门列表')
      try {
        const response = await http.request('GET', `${ASSET_API_BASE_URL}/Project/GetAllProByUser`, {
          headers: DEFAULT_AXIOS_CONFIG.headers,
          params: {
            userID: '1',
            pageIndex: 1,
            pageSize: 1000
          }
        })

        // 适配真实接口的响应格式
        if (response.Success) {
          const data = JSON.parse(response.Data1)
          return {
            code: 200,
            data: data || [],
            message: '获取成功'
          }
        } else {
          console.warn('🔸 销售部门接口返回失败:', response.Message)
          return {
            code: 500,
            data: [],
            message: response.Message || '获取失败'
          }
        }
      } catch (error) {
        console.error('❌ 销售部门接口请求异常:', error)
        return {
          code: 500,
          data: [],
          message: `接口请求失败: ${error.message || '网络错误'}`
        }
      }
    }
  },

  // 获取签约公司列表
  async getCompanyList() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取签约公司列表')
      await mockDelay()
      return {
        code: 200,
        data: mockCompanyList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取签约公司列表')
      try {
        const response = await http.request('GET', `${ASSET_API_BASE_URL}/SignCompany/GetAllRec`, {
          headers: DEFAULT_AXIOS_CONFIG.headers,
          params: {
            userid: '2',
            page: 1,
            rows: 1000000000,
            condition: JSON.stringify({ PROJECT_ID: '', STATUS: '1' })
          }
        })

        // 适配真实接口的响应格式
        if (response.Success) {
          const data = JSON.parse(response.Data1)
          return {
            code: 200,
            data: data || [],
            message: '获取成功'
          }
        } else {
          console.warn('🔸 签约公司接口返回失败:', response.Message)
          return {
            code: 500,
            data: [],
            message: response.Message || '获取失败'
          }
        }
      } catch (error) {
        console.error('❌ 签约公司接口请求异常:', error)
        return {
          code: 500,
          data: [],
          message: `接口请求失败: ${error.message || '网络错误'}`
        }
      }
    }
  },

  // 获取品牌信息
  async getBrandInfo(brandId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取品牌信息', brandId)
      await mockDelay()
      return {
        code: 200,
        data: mockBrandInfo,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取品牌信息', brandId)
      return await http.request('GET', `${MAIN_API_BASE_URL}/Brand/FindWithPager`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: {
          id: brandId,
          pageIndex: 1,
          pageSize: 10
        }
      })
    }
  },

  // 获取业态信息
  async getBusinessInfo(businessId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取业态信息', businessId)
      await mockDelay()
      return {
        code: 200,
        data: mockBusinessInfo,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取业态信息', businessId)
      return await http.request('GET', `${ASSET_API_BASE_URL}/FormatDef/Get`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: { id: businessId }
      })
    }
  },

  // 获取商品分类信息
  async getCategoryInfo(categoryId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取商品分类信息', categoryId)
      await mockDelay()
      return {
        code: 200,
        data: mockCategoryInfo,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取商品分类信息', categoryId)
      return await http.request('GET', `${MAIN_API_BASE_URL}/Category/GetAll`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: { id: categoryId }
      })
    }
  },

  // 获取商铺信息
  async getShopInfo(shopId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取商铺信息', shopId)
      await mockDelay()
      return {
        code: 200,
        data: mockShopInfo,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取商铺信息', shopId)
      return await http.request('GET', `${ASSET_API_BASE_URL}/Shop/Get`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: { id: shopId }
      })
    }
  },

  // 获取门店信息
  async getStoreInfo(storeId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取门店信息', storeId)
      await mockDelay()
      return {
        code: 200,
        data: mockStoreInfo,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 获取门店信息', storeId)
      return await http.request('GET', `${ASSET_API_BASE_URL}/Store/Get`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: { id: storeId }
      })
    }
  },

  // 根据项目ID获取部门列表
  async getDeptListByProject(projectId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 根据项目获取部门列表')
      await mockDelay()
      return {
        code: 200,
        data: mockDeptList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 根据项目获取部门列表', projectId)
      const response = await http.request('GET', `${SECURITY_API_BASE_URL}/OU/GetDHOUAsyn`, {
        headers: {
          'Authorization': DEFAULT_AXIOS_CONFIG.headers.Authorization
        },
        params: {
          channelid: projectId,
          userid: 2
        }
      })

      if (response.Success) {
        const data = JSON.parse(response.Data1)
        const formattedData = data.map(item => ({
          ID: String(item.ID),
          NAME: item.NAME
        }))
        return {
          code: 200,
          data: formattedData || [],
          message: '获取成功'
        }
      } else {
        return {
          code: 500,
          data: [],
          message: response.ErrorMessage || '获取失败'
        }
      }
    }
  },

  // 根据项目ID获取销售部门列表
  async getSellDeptListByProject(projectId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 根据项目获取销售部门列表')
      await mockDelay()
      return {
        code: 200,
        data: mockSellDeptList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 根据项目获取销售部门列表', projectId)
      const response = await http.request('GET', `${SECURITY_API_BASE_URL}/OU/GetSellOUAsyn`, {
        headers: {
          'Authorization': DEFAULT_AXIOS_CONFIG.headers.Authorization
        },
        params: {
          channelid: projectId,
          userid: 2
        }
      })

      if (response.Success) {
        const data = JSON.parse(response.Data1)
        const formattedData = data.map(item => ({
          ID: String(item.ID),
          NAME: item.NAME
        }))
        return {
          code: 200,
          data: formattedData || [],
          message: '获取成功'
        }
      } else {
        return {
          code: 500,
          data: [],
          message: response.ErrorMessage || '获取失败'
        }
      }
    }
  },

  // 根据项目ID获取签约公司列表
  async getCompanyListByProject(projectId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 根据项目获取签约公司列表')
      await mockDelay()
      return {
        code: 200,
        data: mockCompanyList,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 根据项目获取签约公司列表', projectId)
      const response = await http.request('GET', `${ASSET_API_BASE_URL}/SignCompany/GetAllRec`, {
        headers: DEFAULT_AXIOS_CONFIG.headers,
        params: {
          userid: '2',
          page: 1,
          rows: 1000000000,
          condition: JSON.stringify({ PROJECT_ID: projectId, STATUS: '1' })
        }
      })

      if (response.Success) {
        const data = JSON.parse(response.Data1)
        return {
          code: 200,
          data: data || [],
          message: '获取成功'
        }
      } else {
        return {
          code: 500,
          data: [],
          message: response.Message || '获取失败'
        }
      }
    }
  },

  // 根据人员ID获取人员信息
  async getPersonById(personId) {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 根据ID获取人员信息')
      await mockDelay()
      // 模拟人员数据
      const mockPerson = {
        ID: personId,
        NAME: `模拟人员${personId}`,
        TYPE: 5
      }
      return {
        code: 200,
        data: mockPerson,
        message: '获取成功'
      }
    } else {
      console.log('🌐 使用真实接口 - 根据ID获取人员信息', personId)
      const response = await http.request('GET', `${SECURITY_API_BASE_URL}/User/FindUserByCondition`, {
        // 移除headers配置，让http.request自动处理CORS优化
        params: {
          page: 1,
          rows: 10,
          condition: JSON.stringify({ ID: personId, TYPE: 5 })
        }
      })

      // 处理用户API的特殊响应格式
      if (response.Success) {
        const userData = JSON.parse(response.Data1)
        if (userData && userData.length > 0) {
          const person = {
            ID: userData[0].ID,
            NAME: userData[0].NAME,
            TYPE: userData[0].TYPE
          }
          return { code: 200, data: person, message: '获取成功' }
        }
      }

      return { code: 404, data: null, message: '未找到人员信息' }
    }
  },

  // 获取收费规则列表
  async getChargeRules() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取收费规则列表')
      await mockDelay()
      return {
        code: 200,
        data: [
          { ID: '1', NAME: '按月收费' },
          { ID: '2', NAME: '按季收费' },
          { ID: '3', NAME: '按年收费' }
        ],
        message: '获取成功'
      }
    }

    try {
      console.log('🌐 使用真实接口 - 获取收费规则列表')
      const response = await http.request('GET', `${ERP_API_BASE_URL}/LeaseContract/GetChargingRul`)

      console.log('🔧 收费规则原始响应:', response)

      // 参考老项目的数据结构：vm.ChargingRul = JSON.parse(data.Data1);
      if (response.Data1) {
        const chargeRules = JSON.parse(response.Data1)
        console.log('🔧 收费规则解析后数据:', chargeRules)
        console.log('🔧 收费规则第一条记录:', chargeRules[0])
        return {
          code: 200,
          data: chargeRules,
          message: '获取成功'
        }
      } else {
        console.log('🔧 收费规则Data1为空:', response)
        return {
          code: 200,
          data: [],
          message: '暂无数据'
        }
      }
    } catch (error) {
      console.error('获取收费规则失败:', error)
      return {
        code: 500,
        data: [],
        message: error.message || '获取收费规则失败'
      }
    }
  },

  // 获取滞纳金规则列表
  async getLateRules() {
    if (appConfig.useMockData) {
      console.log('🔄 使用模拟数据 - 获取滞纳金规则列表')
      await mockDelay()
      return {
        code: 200,
        data: [
          { ID: '1', Name: '按日计算滞纳金' },
          { ID: '2', Name: '按月计算滞纳金' }
        ],
        message: '获取成功'
      }
    }

    try {
      console.log('🌐 使用真实接口 - 获取滞纳金规则列表')
      const response = await http.request('GET', `${ERP_API_BASE_URL}/Late_Pay_Rules/GetAll`)

      console.log('🔧 滞纳金规则原始响应:', response)
      console.log('🔧 滞纳金规则第一条记录:', response[0])

      // 参考老项目：直接返回数组，字段是ID和Name
      return {
        code: 200,
        data: response || [],
        message: '获取成功'
      }
    } catch (error) {
      console.error('获取滞纳金规则失败:', error)
      return {
        code: 500,
        data: [],
        message: error.message || '获取滞纳金规则失败'
      }
    }
  }
}

// 辅助函数
const mockResponse = (data) => {
  return {
    code: 200,
    data,
    message: '获取成功'
  }
}

const handleResponse = (response) => {
  if (response.data && response.data.Success) {
    return {
      code: 200,
      data: response.data.Data1 ? JSON.parse(response.data.Data1) : response.data,
      message: '获取成功'
    }
  } else {
    return {
      code: 500,
      data: null,
      message: response.data?.Message || '请求失败'
    }
  }
}

// 注意：baseDataApi 已在文件中定义，不需要重复导出 