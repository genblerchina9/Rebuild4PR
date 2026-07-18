import re, os

output_file = 'D:/Rebuild4PR/docs/rpx_analysis_output.txt'
with open(output_file, 'r', encoding='utf-8') as f:
    content = f.read()

sections = content.split('=' * 80)

results = {}
for sec in sections:
    sec = sec.strip()
    if not sec.startswith('FILE:'):
        continue

    lines = sec.split('\n')
    fname = ''
    chinese = []
    tables = []
    args = []

    for line in lines:
        if line.startswith('FILE:'):
            fname = line.replace('FILE:', '').strip()
        elif line.startswith('CHINESE:'):
            ch_text = line.replace('CHINESE:', '').strip()
            ch_text = ch_text.strip("[]")
            chinese = [c.strip().strip("'\"") for c in ch_text.split("', '")]
        elif line.startswith('TABLES:'):
            tb_text = line.replace('TABLES:', '').strip()
            tb_text = tb_text.strip("[]")
            tables = [t.strip().strip("'\"") for t in tb_text.split("', '")]
        elif line.startswith('ARGS:'):
            ar_text = line.replace('ARGS:', '').strip()
            ar_text = ar_text.strip("[]")
            args = [a.strip().strip("'\"") for a in ar_text.split("', '")]
        elif line.startswith('SQL[0]:'):
            sql0 = line.replace('SQL[0]:', '').strip()

    if fname:
        results[fname] = {
            'chinese': chinese,
            'tables': tables,
            'args': args
        }

# Manual purpose mapping based on analysis
purposes = {
    'BHSXSBB.rpx': '百货商品销售报表（按门店/部门汇总销售、成本、税金）',
    'BMFKLXS.rpx': '部门返扣率销售明细（按扣率统计部门商品销售）',
    'BMFSDXS.rpx': '部门分时段销售分析（按部门+时段统计销售金额趋势）',
    'BMRQFSDQS.rpx': '部门日期分时段对比（按日期+时段对比部门销售）',
    'BMSFQHZ.rpx': '部门收付券汇总（按部门汇总优惠券发券/用券金额）',
    'BMSKFS.rpx': '部门收款方式报表（按部门统计各收款方式销售金额）',
    'BMXSBS.rpx': '部门销售笔数统计（按部门汇总销售笔数、件数、客单价）',
    'BMXSHZ.rpx': '部门销售汇总（按部门+商户汇总销售/成本/毛利/税金）',
    'Brand_Sale_Hzbb.rpx': '品牌销售汇总报表（按品牌+部门+商户统计销售）',
    'CFGM.rpx': '储值购买明细（会员卡购买消费记录按门店/卡类型统计）',
    'COUPON_Day_Summary.rpx': '优惠券日记账汇总（按日统计优惠券存取/消费/返利）',
    'COUPON_Month_Summary.rpx': '优惠券月汇总（按月统计优惠券期初/期末余额变动）',
    'COUPON_Year_Summary.rpx': '优惠券年汇总（按年统计优惠券期初/期末余额变动）',
    'CashierTimeReport.rpx': '收款台分时段销售报表（按收款员/时段统计收款额）',
    'CashierTimeReportTrend.rpx': '收款台分时段销售趋势（按收款台/时段趋势分析营业额）',
    'CashierTimeReportTrend_Dealcount.rpx': '收款台分时段交易笔数趋势（按收款台/时段统计交易笔数）',
    'CouponAccount_DealRecord.rpx': '优惠券账户交易记录（会员卡优惠券变动明细查询）',
    'ErrorRateCashierStatement.rpx': '差错率收银员报表（收银员应收/实收/差额统计）',
    'FKDCB.rpx': '付款单查询（应收应付付款单据查询导出）',
    'FKDFY.rpx': '付款单费用查询（付款单费用明细，无SQL可能为模板）',
    'GYSJHHZ.rpx': '商户进货汇总（按商户+部门汇总进货金额/税金）',
    'GYSJXC.rpx': '商户进销存报表（商户进货/退货/销售/成本/结存明细）',
    'HTSKFS.rpx': '合同收款方式报表（按合同+商户统计各收款方式销售）',
    'HTXX.rpx': '合同信息查询（合同号/商户/部门/楼层/品牌/业种等信息）',
    'HYFMDJFHZ.rpx': '会员门店积分汇总（按门店统计会员积分变动汇总）',
    'HYFX1.rpx': '会员分析报表（门店会员新增/消费/同期对比分析）',
    'HYKBKCX.rpx': '会员卡补卡查询（会员补卡记录含新旧卡类型信息）',
    'HYKJFCX.rpx': '会员卡积分查询（按卡号/姓名/手机号查询剩余积分）',
    'HYKSJJCX.rpx': '会员卡升级降级查询（会员卡升降级记录明细）',
    'HYKZK.rpx': '会员卡折扣查询（会员折扣率规则按商品/卡类型查询）',
    'HYQYMX.rpx': '会员权益明细（会员卡权益变动/结余按日期查询）',
    'JGDFX.rpx': '价格带分析（按价格带区间统计销售/交易次数占比）',
    'JLBMCX.rpx': '销售排名查询（按部门统计当日销售/笔数及同比排名）',
    'KFLHY.rpx': '可返利会员查询（可返利积分会员按卡类型/门店筛选）',
    'LSHYXFMXCX.rpx': '零售会员消费明细查询（会员消费商品/金额/折扣明细）',
    'Member_Consume_Detail.rpx': '会员消费明细报表（会员消费金额/折扣/积分详细统计）',
    'Member_Information_Inquiry.rpx': '会员信息查询（会员基本信息/积分/消费金额综合查询）',
    'Merchandising_Record.rpx': '商品销售记录（按商品+部门+商户统计销售数量/金额/成本）',
    'Ou_Sale_Report.rpx': '门店销售综合报表（按门店+核算方式统计销售/成本/毛利/坪效）',
    'OUSKFS.rpx': '门店收款方式报表（按门店+日期统计各收款方式销售）',
    'PPXF_VIP_AGE.rpx': '品牌消费年龄段分析（按部门+年龄段统计VIP消费金额/人数）',
    'PPXX.rpx': '品牌信息查询（品牌ID/名称/拼音码查询，链接品牌销售报表）',
    'PayCentre_Pay_Record.rpx': '收银中心缴款记录（按日期/门店/人员统计缴款金额）',
    'Receipt_Error_Summary.rpx': '长短款汇总报表（门店/收款员应收实收差额统计）',
    'SHXX.rpx': '商户信息查询（商户代码/名称/拼音码查询，链接折扣查询）',
    'SKD.rpx': '收款单查询（收款单据详细信息导出，无SQL为模板）',
    'SKFS_COMMO_SALE.rpx': '收款方式商品销售（按终端/商品/收款方式统计销售金额）',
    'SKTXSBS.rpx': '收款台销售笔数统计（按终端号统计销售金额/笔数/客单价）',
    'SKT_SKFS_HZBB.rpx': '收款台收款方式汇总报表（按终端/收款员/收款方式统计）',
    'SKT_XSDD_HZBB.rpx': '收款台销售地点汇总报表（按销售地点+收款台统计交易笔数/金额）',
    'SKYYJBB.rpx': '收款员月报表（按收款员统计收款/折扣/退货/交易次数）',
    'SPFKLXS.rpx': '商品返扣率销售（按商品/楼层/专柜/品牌统计扣率及销售）',
    'SPFLXSHZ.rpx': '商品分类销售汇总（按分类+部门统计销售数量/金额/优惠）',
    'SPKCBGZ.rpx': '商品库存变动查询（按部门/商品查询库存数量/柜台/仓库数量）',
    'SPSKFS.rpx': '商品收款方式报表（按商品+收款方式交叉统计消费金额）',
    'SPXFMX_SKFS.rpx': '商品消费明细按收款方式（款台+商品+收款方式统计消费）',
    'SPXSMX.rpx': '商品销售明细（按商品+部门统计当日/当期销售和交易次数）',
    'sshyxfmxcx.rpx': '实时会员消费明细查询（会员消费商品/金额/用券/积分明细）',
    'STOCK_SEARCH.rpx': '商品库存查询（按部门/商品/条码查询库存数量/金额）',
    'STOCK_SEARCH2.rpx': '商品库存查询（增强版，含商户/分类/品牌/最后进价）',
    'SaleSummary_For_LastSupplier.rpx': '末次供应商销售汇总（按商户+商品统计已核销售/折扣）',
    'SupplierSaleSummary.rpx': '商户销售汇总报表（按商户+部门统计营业额/成本/毛利）',
    'Userquery.rpx': '人员信息查询（人员代码/姓名/部门/类型/状态查询）',
    'VIPSKL.rpx': 'VIP刷卡率报表（按收款员统计刷卡率/交易数）',
    'VIP_XFQKTJB.rpx': 'VIP消费情况统计表（按部门+商品大类统计消费/折扣占比）',
    'VIP_XFQKTJB000.rpx': 'VIP消费情况统计表（修改版备份000）',
    'VIP_XFQKTJB111.rpx': 'VIP消费情况统计表（修改版备份111）',
    'WBSHXFHZ.rpx': '外商铺消费汇总（外部餐饮商铺消费按商户汇总）',
    'WBSHXFMX.rpx': '外商铺消费明细（外部餐饮商铺消费卡号/金额明细）',
    'YFD.rpx': '应付单查询（采购应付单据含税/税率/结算金额）',
    'YHQFF.rpx': '优惠券发放查询（优惠券发放规则+活动+商品关联查询）',
    'YHQSY.rpx': '优惠券使用查询（优惠券使用规则+活动+商品关联查询）',
    'YHQXFHZ.rpx': '优惠券消费汇总（按卡号/优惠券统计消费金额汇总）',
    'YHQYECX.rpx': '优惠券余额查询（会员优惠券余额/有效期/活动名称查询）',
    'ZKJECX.rpx': '折扣金额查询（按商品/部门/折扣率/折扣类型统计折扣明细）',
    'jf.rpx': '积分余额查询（按门店统计积分余额）',
    'xsmlb.rpx': '销售毛利状况分析表（按业种/品牌统计销售/毛利/坪效对比）',
    'zlspxscx.rpx': '租赁商品销售查询（按商品+合同+商户统计租赁商品销售）',
}

# Print as markdown table
print('| 文件名 | 报表用途（根据中文列标题和SQL推断） | 涉及数据库表 | 查询参数 |')
print('|--------|------|------|------|')
for fname in sorted(results.keys()):
    r = results[fname]
    purpose = purposes.get(fname, '')
    table_str = ', '.join([t for t in r['tables'] if t and t != "''"])
    arg_str = ', '.join([a for a in r['args'] if a and a != "''"])
    print(f'| {fname} | {purpose} | {table_str} | {arg_str} |')
