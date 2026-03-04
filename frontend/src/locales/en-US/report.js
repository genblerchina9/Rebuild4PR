/**
 * Report module translations - English
 * Includes: contract expiry alert, shop ledger, lease rate analysis, leasing progress, revenue monthly, collection alert
 */
export default {
  report: {
    // ==================== Contract Expiry Alert ====================
    contractExpiry: {
      title: 'Contract Expiry Alert',
      // Alert cards
      within30Days: 'Expiring in 30 Days',
      within90Days: 'Expiring in 90 Days',
      within180Days: 'Expiring in 180 Days',
      within1Year: 'Expiring in 1 Year',
      // Filters
      expiryRange: 'Expiry Range',
      building: 'Building',
      businessType: 'Business Type',
      days30: 'Within 30 days',
      days90: 'Within 90 days',
      days180: 'Within 180 days',
      days365: 'Within 1 year',
      // Business type options
      bizRetail: 'Retail',
      bizFood: 'Food & Beverage',
      bizEntertainment: 'Entertainment',
      bizService: 'Service',
      // Table columns
      contractNo: 'Contract No.',
      merchantName: 'Merchant',
      brandName: 'Brand',
      shopName: 'Shop',
      floorName: 'Floor',
      leaseArea: 'Lease Area (sqm)',
      monthlyRent: 'Monthly Rent',
      contractStart: 'Start Date',
      contractEnd: 'End Date',
      remainingDays: 'Days Left',
      contractStatus: 'Status',
      dayUnit: ' days',
    },
    // ==================== Collection Alert ====================
    collection: {
      totalReceivable: 'Total Receivable',
      totalReceived: 'Total Received',
      overdueAmount: 'Overdue Amount',
      overdueBillCount: 'Overdue Bills',
      avgOverdueDays: 'Avg Overdue Days',
      overdueDaysDistribution: 'Overdue Days Distribution',
      overdueAmountRatio: 'Overdue Amount Ratio',
      normalAmount: 'Normal Amount',
      billCount: 'Bill Count',
      unitBill: ' bills',
      days1to30: '1-30 Days',
      days31to60: '31-60 Days',
      days61to90: '61-90 Days',
      daysOver90: 'Over 90 Days',
      descTitle: 'Notes',
      desc1: 'Overdue amount is the total of unpaid bills past their due date. Data is updated daily.',
      desc2: 'Overdue days are calculated from the day after the bill due date. Average overdue days is the weighted average of all overdue bills.',
      desc3: 'It is recommended to focus on merchants overdue for more than 90 days and promptly initiate collection or legal procedures.',
    },

    // ==================== Revenue Monthly ====================
    revenue: {
      // KPI cards
      receivableTotal: 'Total Receivable',
      receivedAmount: 'Amount Received',
      arrearsAmount: 'Arrears Amount',
      collectionRate: 'Collection Rate',
      // Chart titles
      trendTitle: 'Monthly Revenue Trend (Last 12 Months)',
      compositionTitle: 'Fee Item Composition',
      floorCompareTitle: 'Floor Revenue Comparison',
      // Legend
      receivable: 'Receivable',
      received: 'Received',
      // Pie chart categories
      fixedRent: 'Fixed Rent',
      propertyFee: 'Property Fee',
      promotionFund: 'Promotion Fund',
      otherFee: 'Other',
      // Units
      tenThousand: '0k',
    },

    // ==================== Lease Rate Analysis ====================
    leaseRate: {
      title: 'Lease Rate Analysis',
      totalLeasableArea: 'Total Leasable Area',
      leasedArea: 'Leased Area',
      vacantArea: 'Vacant Area',
      overallLeaseRate: 'Overall Lease Rate',
      floorLeaseRate: 'Lease Rate by Floor',
      floorLeaseRateChart: 'Lease Rate by Floor',
      bizLeaseRate: 'Lease Rate by Business Type',
      businessTypeLeaseRateChart: 'Lease Rate by Business Type',
      detailTable: 'Detail Table',
      targetLine: 'Target',
      footerTotal: 'Total',
      colName: 'Name',
      totalShops: 'Total Shops',
      leasedShops: 'Leased Shops',
      colTotalShops: 'Total Shops',
      colRentedShops: 'Leased Shops',
      colTotalArea: 'Total Area (sqm)',
      colLeasedArea: 'Leased Area (sqm)',
      colRentedArea: 'Leased Area (sqm)',
      colVacantArea: 'Vacant Area (sqm)',
      colLeaseRate: 'Lease Rate (%)',
    },

    // ==================== Leasing Progress ====================
    leasing: {
      title: 'Leasing Progress Overview',
      totalShops: 'Total Shops',
      signRate: 'Signing Rate',
      openRate: 'Opening Rate',
      activeIntentions: 'Active Intentions',
      progressDistribution: 'Progress Distribution',
      floorSignRate: 'Signing Rate by Floor',
      bizSignStats: 'Signing by Business Type',
      signed: 'Signed',
      unsigned: 'Unsigned',
      statusEntered: 'Entered',
      statusRenovating: 'Renovating',
      statusSigned: 'Signed',
      statusActive: 'With Intention',
      statusNegotiating: 'Negotiating',
      statusVacant: 'Vacant',
      statusReserved: 'Reserved',
      statusMaintenance: 'Maintenance',
    },

    // ==================== Shop Ledger ====================
    shopLedger: {
      title: 'Shop Ledger Overview',
      // Stat cards
      totalShops: 'Total Shops',
      totalGLA: 'Total GLA',
      rentedArea: 'Rented Area',
      vacantArea: 'Vacant Area',
      leaseRate: 'Lease Rate',
      avgRentPrice: 'Avg. Rent Price',
      // Filters
      building: 'Building',
      floor: 'Floor',
      businessType: 'Business Type',
      shopStatus: 'Shop Status',
      keyword: 'Keyword',
      keywordPlaceholder: 'Shop code/name/merchant/brand',
      // Table columns
      colBuilding: 'Building',
      colFloor: 'Floor',
      colShopCode: 'Shop Code',
      colShopName: 'Shop Name',
      colArea: 'Area',
      colRentableArea: 'Rentable Area',
      colBusinessType: 'Business Type',
      colShopStatus: 'Shop Status',
      colMerchant: 'Merchant',
      colBrand: 'Brand',
      colContractNo: 'Contract No.',
      colContractPeriod: 'Contract Period',
      colMonthlyRent: 'Monthly Rent',
      colLeasingStatus: 'Leasing Status',
      // Shop status labels
      statusRented: 'Rented',
      statusAvailable: 'Available',
      statusReserved: 'Reserved',
      statusMaintenance: 'Maintenance',
    },
  },
}
