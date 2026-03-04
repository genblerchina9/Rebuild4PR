#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""Insert 5 default print templates into print_template table."""

import json
import sys
import os

# Add the mysql-query skill path
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..', '..', '.claude', 'skills', 'mysql-query', 'scripts'))

import pymysql

# Read database config
config_path = os.path.join(os.path.dirname(__file__), '..', '..', '.claude', 'skills', 'mysql-query', 'config', 'databases.json')
with open(config_path, 'r', encoding='utf-8') as f:
    db_config = json.load(f)

# Use the default database config
db = db_config['default']
conn = pymysql.connect(
    host=db['host'],
    port=db['port'],
    user=db['user'],
    password=db['password'],
    database=db['database'],
    charset=db.get('charset', 'utf8mb4'),
    connect_timeout=db.get('connect_timeout', 30)
)

templates = [
    {
        "id": 1001,
        "template_key": "CONTRACT",
        "template_name": "招商租赁合同（标准模板）",
        "paper_type": "A4",
        "orientation": "PORTRAIT",
        "template_json": {"panels":[{"width":210,"height":296.6,"paperNumberDisabled":True,"printElements":[
            {"options":{"left":15,"top":15,"height":20,"width":180,"title":"公司名称","field":"orgName","testData":"____________商业管理有限公司","fontSize":16,"fontWeight":"bold","textAlign":"center","lineHeight":20},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":40,"height":22,"width":180,"testData":"招商租赁合同","fontSize":20,"fontWeight":"bold","textAlign":"center","lineHeight":22},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":65,"height":13,"width":75,"field":"contractNo","testData":"HT-2026-001","fontSize":9,"textAlign":"right","color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":82,"height":14,"width":60,"testData":"甲方信息","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":97,"height":11,"width":30,"testData":"组织名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":97,"height":11,"width":60,"field":"orgName","testData":"示例商业管理公司","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":97,"height":11,"width":25,"testData":"部门：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":97,"height":11,"width":60,"field":"deptName","testData":"招商部","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":110,"height":11,"width":30,"testData":"签约代表：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":110,"height":11,"width":60,"field":"signPerson","testData":"张三","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":126,"height":14,"width":60,"testData":"乙方信息","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":141,"height":11,"width":30,"testData":"商户名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":141,"height":11,"width":60,"field":"merchantName","testData":"示例商户有限公司","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":141,"height":11,"width":25,"testData":"品牌：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":141,"height":11,"width":60,"field":"brandName","testData":"示例品牌","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":154,"height":11,"width":30,"testData":"签约公司：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":154,"height":11,"width":150,"field":"signCompany","testData":"签约方公司名","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":170,"height":14,"width":90,"testData":"一、租赁标的","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":185,"height":11,"width":30,"testData":"资产位置：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":185,"height":11,"width":60,"field":"assetName","testData":"A栋1层101室","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":185,"height":11,"width":30,"testData":"租赁面积：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":185,"height":11,"width":30,"field":"leaseArea","testData":"120.50㎡","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":198,"height":11,"width":25,"testData":"业态：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":40,"top":198,"height":11,"width":60,"field":"businessType","testData":"餐饮","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":214,"height":14,"width":90,"testData":"二、租赁期限","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":229,"height":11,"width":30,"testData":"合同期限：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":229,"height":11,"width":150,"field":"contractPeriod","testData":"2026年01月01日 至 2028年12月31日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":242,"height":11,"width":30,"testData":"装修起始：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":242,"height":11,"width":60,"field":"renovationStart","testData":"2025年12月01日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":242,"height":11,"width":30,"testData":"装修截止：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":242,"height":11,"width":60,"field":"renovationEnd","testData":"2025年12月31日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":255,"height":11,"width":30,"testData":"开业日期：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":255,"height":11,"width":60,"field":"openingDate","testData":"2026年01月15日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":271,"height":14,"width":90,"testData":"三、租金与费用","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":286,"height":11,"width":30,"testData":"租金方式：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":286,"height":11,"width":60,"field":"rentCalculation","testData":"固定租金","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":286,"height":11,"width":30,"testData":"标准租金：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":286,"height":11,"width":55,"field":"standardRent","testData":"10,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":299,"height":11,"width":30,"testData":"物业费：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":299,"height":11,"width":60,"field":"managementFee","testData":"2,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":299,"height":11,"width":30,"testData":"推广基金：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":299,"height":11,"width":55,"field":"promotionFund","testData":"500.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":315,"height":14,"width":90,"testData":"四、押金与付款","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":330,"height":11,"width":30,"testData":"押金金额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":330,"height":11,"width":60,"field":"depositAmount","testData":"30,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":330,"height":11,"width":25,"testData":"大写：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":330,"height":11,"width":60,"field":"depositAmountCN","testData":"叁万元整","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":343,"height":11,"width":30,"testData":"付款方式：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":343,"height":11,"width":60,"field":"paymentMethod","testData":"月付","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":343,"height":11,"width":30,"testData":"收款类型：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":343,"height":11,"width":55,"field":"paymentCollectionType","testData":"对公转账","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":362,"height":14,"width":90,"testData":"五、费用计划","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":378,"height":11,"width":30,"testData":"合计金额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":378,"height":11,"width":60,"field":"totalPlanAmount","testData":"360,000.00","fontSize":9,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":378,"height":11,"width":25,"testData":"大写：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":378,"height":11,"width":60,"field":"totalPlanAmountCN","testData":"叁拾陆万元整","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":395,"height":120,"width":180,"field":"paymentPlans","fontSize":9,"columns":[[{"title":"期数","field":"periodNum","width":40,"align":"center"},{"title":"费用周期","field":"periodRange","width":150},{"title":"应付金额（元）","field":"planAmount","width":90,"align":"right"},{"title":"付款日期","field":"dueDate","width":80,"align":"center"}]]},"printElementType":{"type":"table"}},
            {"options":{"left":15,"top":530,"height":14,"width":90,"testData":"六、特殊约定","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":545,"height":40,"width":180,"field":"specialTerms","testData":"特殊约定条款内容","fontSize":9,"lineHeight":16},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":600,"height":11,"width":80,"testData":"甲方（盖章）：","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":600,"height":11,"width":80,"testData":"乙方（盖章）：","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":640,"height":11,"width":80,"testData":"签约日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":640,"height":11,"width":80,"testData":"签约日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}}
        ]}]}
    },
    {
        "id": 1002,
        "template_key": "BILL",
        "template_name": "缴费通知单（标准模板）",
        "paper_type": "A4",
        "orientation": "PORTRAIT",
        "template_json": {"panels":[{"width":210,"height":296.6,"paperNumberDisabled":True,"printElements":[
            {"options":{"left":15,"top":15,"height":20,"width":180,"testData":"____________商业管理有限公司","fontSize":16,"fontWeight":"bold","textAlign":"center","lineHeight":20},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":40,"height":22,"width":180,"testData":"缴费通知单","fontSize":20,"fontWeight":"bold","textAlign":"center","lineHeight":22},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":65,"height":11,"width":75,"field":"billNo","testData":"BILL-2026-001","fontSize":9,"textAlign":"right","color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":82,"height":13,"width":90,"field":"merchantName","testData":"致：示例商户有限公司","fontSize":10.5},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":100,"height":11,"width":30,"testData":"合同编号：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":100,"height":11,"width":60,"field":"contractNo","testData":"HT-2026-001","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":118,"height":11,"width":30,"testData":"租赁资产：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":118,"height":11,"width":60,"field":"assetName","testData":"A栋1层101室","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":118,"height":11,"width":25,"testData":"期数：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":118,"height":11,"width":60,"field":"periodNum","testData":"第1期","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":133,"height":11,"width":30,"testData":"计费周期：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":133,"height":11,"width":100,"field":"periodRange","testData":"2026-01-01 ~ 2026-03-31","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":148,"height":11,"width":30,"testData":"出单日期：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":148,"height":11,"width":60,"field":"billDate","testData":"2026-01-01","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":148,"height":11,"width":30,"testData":"缴费期限：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":148,"height":11,"width":55,"field":"dueDate","testData":"2026-01-15","fontSize":9,"color":"#cc0000","fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":168,"height":14,"width":60,"testData":"费用明细","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":185,"height":100,"width":180,"field":"fees","fontSize":9,"columns":[[{"title":"序号","field":"index","width":35,"align":"center"},{"title":"费用项目","field":"feeItemName","width":110},{"title":"费用类型","field":"feeTypeLabel","width":60,"align":"center"},{"title":"计费月份","field":"yearMonth","width":60,"align":"center"},{"title":"原金额(元)","field":"originalAmount","width":75,"align":"right"},{"title":"实际金额(元)","field":"actualAmount","width":75,"align":"right"}]]},"printElementType":{"type":"table"}},
            {"options":{"left":15,"top":300,"height":13,"width":40,"testData":"大写金额：","fontSize":10},"printElementType":{"type":"text"}},
            {"options":{"left":55,"top":300,"height":13,"width":135,"field":"totalActualCN","testData":"壹万贰仟元整","fontSize":10,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":320,"height":11,"width":30,"testData":"原金额合计：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":50,"top":320,"height":11,"width":50,"field":"totalOriginal","testData":"12,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":320,"height":11,"width":30,"testData":"实际合计：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":145,"top":320,"height":11,"width":50,"field":"totalActual","testData":"12,000.00","fontSize":9,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":350,"height":22,"width":180,"testData":"请于缴费期限前将上述费用汇至指定账户。如有疑问请联系物业管理处。","fontSize":9,"lineHeight":14,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":390,"height":11,"width":80,"testData":"物业管理处（盖章）","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":415,"height":11,"width":80,"testData":"日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":445,"height":11,"width":180,"testData":"- - - - - - - - - - 回执联（商户留存）- - - - - - - - - -","fontSize":8,"textAlign":"center","color":"#999999"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":462,"height":11,"width":30,"testData":"商户名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":462,"height":11,"width":60,"field":"merchantName","testData":"示例商户","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":462,"height":11,"width":30,"testData":"应缴金额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":462,"height":11,"width":55,"field":"totalActual","testData":"12,000.00","fontSize":9,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":477,"height":11,"width":80,"testData":"商户签收：______________","fontSize":9},"printElementType":{"type":"text"}}
        ]}]}
    },
    {
        "id": 1003,
        "template_key": "MONTHLY_FEE",
        "template_name": "月度费用明细表（标准模板）",
        "paper_type": "A4",
        "orientation": "LANDSCAPE",
        "template_json": {"panels":[{"width":296.6,"height":210,"paperNumberDisabled":True,"printElements":[
            {"options":{"left":15,"top":10,"height":20,"width":266,"testData":"月度费用明细表","fontSize":18,"fontWeight":"bold","textAlign":"center","lineHeight":20},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":35,"height":11,"width":30,"testData":"合同编号：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":35,"height":11,"width":60,"field":"contractNo","testData":"HT-2026-001","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":35,"height":11,"width":30,"testData":"商户名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":150,"top":35,"height":11,"width":60,"field":"merchantName","testData":"示例商户","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":48,"height":11,"width":25,"testData":"品牌：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":40,"top":48,"height":11,"width":60,"field":"brandName","testData":"示例品牌","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":48,"height":11,"width":30,"testData":"资产位置：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":150,"top":48,"height":11,"width":60,"field":"assetName","testData":"A栋1层101室","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":61,"height":11,"width":30,"testData":"租赁面积：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":61,"height":11,"width":50,"field":"leaseArea","testData":"120.50 ㎡","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":61,"height":11,"width":30,"testData":"合同期限：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":150,"top":61,"height":11,"width":120,"field":"contractPeriod","testData":"2026-01-01 至 2028-12-31","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":80,"height":100,"width":266,"field":"fees","fontSize":8,"columns":[[{"title":"序号","field":"index","width":30,"align":"center"},{"title":"月份","field":"yearMonth","width":50,"align":"center"},{"title":"期数","field":"periodNum","width":30,"align":"center"},{"title":"费用项目","field":"feeItemName","width":80},{"title":"类型","field":"feeTypeLabel","width":40,"align":"center"},{"title":"来源","field":"feeSourceLabel","width":40,"align":"center"},{"title":"原金额","field":"originalAmount","width":55,"align":"right"},{"title":"折扣","field":"discountRate","width":35,"align":"center"},{"title":"实际金额","field":"actualAmount","width":55,"align":"right"},{"title":"免租","field":"isFreeLabel","width":30,"align":"center"},{"title":"递增","field":"isIncreaseLabel","width":30,"align":"center"}]]},"printElementType":{"type":"table"}},
            {"options":{"left":15,"top":192,"height":11,"width":35,"testData":"原金额合计：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":50,"top":192,"height":11,"width":50,"field":"totalOriginal","testData":"360,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":120,"top":192,"height":11,"width":30,"testData":"实际合计：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":150,"top":192,"height":11,"width":50,"field":"totalActual","testData":"350,000.00","fontSize":9,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":220,"top":192,"height":11,"width":30,"testData":"免租合计：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":250,"top":192,"height":11,"width":30,"field":"totalFree","testData":"10,000.00","fontSize":9},"printElementType":{"type":"text"}}
        ]}]}
    },
    {
        "id": 1004,
        "template_key": "RENOVATION_NOTICE",
        "template_name": "装修进场通知单（标准模板）",
        "paper_type": "A4",
        "orientation": "PORTRAIT",
        "template_json": {"panels":[{"width":210,"height":296.6,"paperNumberDisabled":True,"printElements":[
            {"options":{"left":15,"top":15,"height":20,"width":180,"testData":"____________商业管理有限公司","fontSize":16,"fontWeight":"bold","textAlign":"center","lineHeight":20},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":40,"height":22,"width":180,"testData":"装修进场通知单","fontSize":20,"fontWeight":"bold","textAlign":"center","lineHeight":22},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":72,"height":14,"width":60,"testData":"商户信息","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":88,"height":11,"width":30,"testData":"商户名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":88,"height":11,"width":60,"field":"merchantName","testData":"示例商户有限公司","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":88,"height":11,"width":30,"testData":"合同编号：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":88,"height":11,"width":55,"field":"contractNo","testData":"HT-2026-001","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":101,"height":11,"width":25,"testData":"品牌：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":40,"top":101,"height":11,"width":65,"field":"brandName","testData":"示例品牌","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":101,"height":11,"width":30,"testData":"商铺位置：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":101,"height":11,"width":55,"field":"shopName","testData":"A栋1层101室","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":120,"height":14,"width":60,"testData":"装修信息","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":136,"height":11,"width":30,"testData":"装修类型：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":136,"height":11,"width":60,"field":"renovationTypeLabel","testData":"新店装修","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":136,"height":11,"width":30,"testData":"装修预算：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":136,"height":11,"width":55,"field":"renovationBudget","testData":"50,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":149,"height":11,"width":30,"testData":"施工单位：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":149,"height":11,"width":150,"field":"renovationCompany","testData":"XX装修工程有限公司","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":175,"height":11,"width":30,"testData":"装修说明：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":175,"height":30,"width":150,"field":"renovationDescription","testData":"商铺内部装修施工","fontSize":9,"lineHeight":15},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":212,"height":14,"width":60,"testData":"时间安排","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":228,"height":11,"width":35,"testData":"计划开工日：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":50,"top":228,"height":11,"width":55,"field":"plannedStartDate","testData":"2026-01-01","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":228,"height":11,"width":35,"testData":"计划完工日：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":145,"top":228,"height":11,"width":50,"field":"plannedEndDate","testData":"2026-02-28","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":241,"height":11,"width":30,"testData":"装修工期：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":241,"height":11,"width":60,"field":"renovationPeriod","testData":"60天","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":260,"height":14,"width":60,"testData":"联系方式","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":276,"height":11,"width":35,"testData":"商户联系人：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":50,"top":276,"height":11,"width":55,"field":"merchantContact","testData":"李四","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":276,"height":11,"width":25,"testData":"电话：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":276,"height":11,"width":60,"field":"merchantContactPhone","testData":"13800138000","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":289,"height":11,"width":35,"testData":"装修负责人：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":50,"top":289,"height":11,"width":55,"field":"renovationManager","testData":"王五","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":289,"height":11,"width":25,"testData":"电话：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":289,"height":11,"width":60,"field":"renovationManagerPhone","testData":"13900139000","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":310,"height":11,"width":25,"testData":"备注：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":40,"top":310,"height":30,"width":155,"field":"remark","testData":"","fontSize":9,"lineHeight":15},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":370,"height":40,"width":180,"testData":"注意事项：\n1. 装修施工应严格遵守物业管理规定\n2. 施工时间：每日 8:00-18:00\n3. 不得影响其他商户正常经营\n4. 装修垃圾须当日清运","fontSize":8,"lineHeight":13,"color":"#999999"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":440,"height":11,"width":80,"testData":"物业管理处（盖章）","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":440,"height":11,"width":80,"testData":"商户签收：______________","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":460,"height":11,"width":80,"testData":"日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":460,"height":11,"width":80,"testData":"日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}}
        ]}]}
    },
    {
        "id": 1005,
        "template_key": "COLLECTION_NOTICE",
        "template_name": "催缴通知单（标准模板）",
        "paper_type": "A4",
        "orientation": "PORTRAIT",
        "template_json": {"panels":[{"width":210,"height":296.6,"paperNumberDisabled":True,"printElements":[
            {"options":{"left":15,"top":15,"height":20,"width":180,"testData":"____________商业管理有限公司","fontSize":16,"fontWeight":"bold","textAlign":"center","lineHeight":20},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":40,"height":22,"width":180,"testData":"催缴通知单","fontSize":20,"fontWeight":"bold","textAlign":"center","lineHeight":22,"color":"#cc0000"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":72,"height":13,"width":90,"field":"merchantName","testData":"致：示例商户有限公司","fontSize":10.5},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":92,"height":11,"width":30,"testData":"合同编号：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":92,"height":11,"width":60,"field":"contractNo","testData":"HT-2026-001","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":112,"height":14,"width":60,"testData":"欠费汇总","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":128,"height":11,"width":30,"testData":"欠费总额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":128,"height":11,"width":60,"field":"totalOwed","testData":"36,000.00","fontSize":10,"fontWeight":"bold","color":"#cc0000"},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":128,"height":11,"width":25,"testData":"大写：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":135,"top":128,"height":11,"width":60,"field":"totalOwedCN","testData":"叁万陆仟元整","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":143,"height":11,"width":30,"testData":"应缴总额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":143,"height":11,"width":55,"field":"totalAmount","testData":"50,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":143,"height":11,"width":30,"testData":"已缴金额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":143,"height":11,"width":55,"field":"totalPaid","testData":"14,000.00","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":158,"height":11,"width":25,"testData":"滞纳金：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":40,"top":158,"height":11,"width":55,"field":"totalLateFee","testData":"1,200.00","fontSize":9,"color":"#cc0000"},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":158,"height":11,"width":35,"testData":"最长逾期：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":145,"top":158,"height":11,"width":50,"field":"maxOverdueDays","testData":"45天","fontSize":9,"color":"#cc0000"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":180,"height":14,"width":60,"testData":"欠费明细","fontSize":11,"fontWeight":"bold"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":198,"height":100,"width":180,"field":"bills","fontSize":9,"columns":[[{"title":"序号","field":"index","width":30,"align":"center"},{"title":"账单编号","field":"billNo","width":85},{"title":"费用周期","field":"periodRange","width":95},{"title":"应缴金额(元)","field":"planAmount","width":70,"align":"right"},{"title":"缴费期限","field":"dueDate","width":60,"align":"center"},{"title":"逾期天数","field":"overdueDays","width":45,"align":"center"},{"title":"滞纳金(元)","field":"lateFeeAmount","width":60,"align":"right"}]]},"printElementType":{"type":"table"}},
            {"options":{"left":15,"top":320,"height":30,"width":180,"testData":"请贵司收到本通知后 7 个工作日内将上述欠款（含滞纳金）汇至我方指定账户。逾期未缴，我方将按照合同约定采取相应措施。","fontSize":9,"lineHeight":14},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":370,"height":11,"width":80,"testData":"物业管理处（盖章）","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":395,"height":11,"width":80,"testData":"日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":425,"height":11,"width":180,"testData":"- - - - - - - - - - 回执联（商户留存）- - - - - - - - - -","fontSize":8,"textAlign":"center","color":"#999999"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":442,"height":11,"width":30,"testData":"商户名称：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":45,"top":442,"height":11,"width":60,"field":"merchantName","testData":"示例商户","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":442,"height":11,"width":30,"testData":"欠费总额：","fontSize":9,"color":"#666666"},"printElementType":{"type":"text"}},
            {"options":{"left":140,"top":442,"height":11,"width":55,"field":"totalOwed","testData":"36,000.00","fontSize":9,"fontWeight":"bold","color":"#cc0000"},"printElementType":{"type":"text"}},
            {"options":{"left":15,"top":457,"height":11,"width":80,"testData":"商户签收：______________","fontSize":9},"printElementType":{"type":"text"}},
            {"options":{"left":110,"top":457,"height":11,"width":80,"testData":"日期：____年____月____日","fontSize":9},"printElementType":{"type":"text"}}
        ]}]}
    }
]

try:
    cursor = conn.cursor()
    for t in templates:
        json_str = json.dumps(t["template_json"], ensure_ascii=False)
        cursor.execute(
            "INSERT INTO print_template (id, template_key, template_name, template_json, paper_type, orientation, is_default, version, status, create_by, create_time, update_time, deleted) "
            "VALUES (%s, %s, %s, %s, %s, %s, 1, 1, 1, 'system', NOW(), NOW(), 0)",
            (t["id"], t["template_key"], t["template_name"], json_str, t["paper_type"], t["orientation"])
        )
        print("Inserted: {} - {}".format(t["template_key"], t["template_name"]))
    conn.commit()
    print("\nAll 5 templates inserted successfully!")
finally:
    conn.close()
