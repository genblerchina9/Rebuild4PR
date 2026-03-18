#!/bin/bash
# 诺诺开票接口测试脚本
# 使用方式：./test_nuonuo.sh [模式]
# 模式: 1=项目实现, 2=官方示例, 3=航信NEW格式

MODE=${1:-1}

# ==================== 配置参数 ====================
URL="https://sandbox.nuonuo.com/open/v1/services"
APP_KEY="78607195"
APP_SECRET="78607195F65F5B3D406A"
ACCESS_TOKEN="77f21f617f87135fcd97ef1ueud3dxdi"
TAX_NUM="339901999999199"

# 生成签名参数
SENID=$(cat /proc/sys/kernel/random/uuid 2>/dev/null | tr -d '-' || echo "test12345678901234567890123456")
NONCE=$(shuf -i 10000000-99999999 -n 1 2>/dev/null || echo "12345678")
TIMESTAMP=$(date +%s)

# 计算签名 (SHA256大写)
RAW="${APP_SECRET}${NONCE}${TIMESTAMP}${SENID}${APP_KEY}"
SIGN=$(echo -n "$RAW" | sha256sum | awk '{print toupper($1)}')

echo "========================================"
echo "诺诺开票接口测试 - 模式 $MODE"
echo "========================================"
echo "URL: $URL"
echo "senid: $SENID"
echo "nonce: $NONCE"
echo "timestamp: $TIMESTAMP"
echo "签名原文: $RAW"
echo "签名结果: $SIGN"
echo "========================================"

# 根据模式构建请求体
if [ "$MODE" == "1" ]; then
    # 模式1：项目当前实现
    BODY=$(cat <<EOF
{
  "senid": "$SENID",
  "nonce": "$NONCE",
  "timestamp": "$TIMESTAMP",
  "appkey": "$APP_KEY",
  "order": {
    "orderNo": "TEST$(date +%Y%m%d%H%M%S)",
    "invoiceDate": "$(date '+%Y-%m-%d %H:%M:%S')",
    "invoiceType": "1",
    "invoiceLine": "pc",
    "listFlag": "0",
    "naturalPersonFlag": "0",
    "showCheckerType": "0",
    "showBankAccountType": "0",
    "salerTaxNum": "$TAX_NUM",
    "salerName": "测试公司",
    "extensionNumber": "923",
    "buyerName": "测试购方",
    "buyerPhone": "13800138000",
    "email": "test@example.com",
    "pushMode": "2",
    "invoiceDetail": [
      {
        "goodsCode": "3040602040000000000",
        "goodsName": "测试商品",
        "unit": "次",
        "num": "1",
        "price": "100.00",
        "taxRate": "0.06",
        "withTaxFlag": "1",
        "taxExcludedAmount": "94.34",
        "tax": "5.66",
        "taxIncludedAmount": "100.00",
        "invoiceLineProperty": "0",
        "favouredPolicyFlag": "0",
        "deduction": "0",
        "zeroRateFlag": ""
      }
    ]
  }
}
EOF
)
elif [ "$MODE" == "2" ]; then
    # 模式2：官方示例格式
    BODY=$(cat <<EOF
{
  "senid": "$SENID",
  "nonce": "$NONCE",
  "timestamp": "$TIMESTAMP",
  "appkey": "$APP_KEY",
  "order": {
    "orderNo": "TEST$(date +%Y%m%d%H%M%S)",
    "invoiceDate": "$(date '+%Y-%m-%d %H:%M:%S')",
    "invoiceType": "1",
    "invoiceLine": "p",
    "listFlag": "0",
    "naturalPersonFlag": "0",
    "showCheckerType": "0",
    "showAddressTelType": "0",
    "showBankAccountType": "0",
    "extensionNumber": "0",
    "salerTaxNum": "$TAX_NUM",
    "salerName": "测试公司",
    "buyerName": "企业名称/个人",
    "buyerTaxNum": "",
    "buyerPhone": "15858585858",
    "buyerTel": "",
    "buyerAddress": "",
    "buyerAccount": "",
    "email": "test@xx.com",
    "pushMode": "1",
    "remark": "测试开票",
    "clerk": "张三",
    "payee": "李四",
    "checker": "王五",
    "invoiceDetail": [
      {
        "goodsCode": "1090511030000000000",
        "goodsName": "电脑",
        "specType": "y460",
        "unit": "台",
        "num": "1",
        "price": "1",
        "taxRate": "0.13",
        "withTaxFlag": "1",
        "taxExcludedAmount": "0.88",
        "tax": "0.12",
        "taxIncludedAmount": "1",
        "invoiceLineProperty": "0",
        "favouredPolicyFlag": "0",
        "zeroRateFlag": "0",
        "deduction": "0"
      }
    ]
  }
}
EOF
)
else
    # 模式3：航信NEW格式
    BODY=$(cat <<EOF
{
  "senid": "$SENID",
  "nonce": "$NONCE",
  "timestamp": "$TIMESTAMP",
  "appkey": "$APP_KEY",
  "order": {
    "orderNo": "TEST$(date +%Y%m%d%H%M%S)",
    "invoiceDate": "$(date '+%Y-%m-%d %H:%M:%S')",
    "invoiceType": "1",
    "invoiceLine": "pc",
    "listFlag": "0",
    "naturalPersonFlag": "0",
    "showCheckerType": "1",
    "showBankAccountType": "2",
    "salerTaxNum": "$TAX_NUM",
    "salerName": "测试公司",
    "salerTel": "0512-88888888",
    "salerAddress": "江苏省苏州市测试地址",
    "salerAccount": "中国工商银行 1234567890",
    "buyerName": "个人",
    "buyerTaxNum": "",
    "buyerPhone": "18862461564",
    "email": "test@qq.com",
    "pushMode": "2",
    "remark": "测试开票",
    "clerk": "测试开票人",
    "payee": "测试收款人",
    "checker": "测试复核人",
    "invoiceDetail": [
      {
        "goodsCode": "1040201990000000000",
        "goodsName": "测试商品",
        "unit": "件",
        "num": "1",
        "price": "359",
        "taxRate": "0.13",
        "withTaxFlag": "1",
        "taxExcludedAmount": "317.7",
        "tax": "41.3",
        "taxIncludedAmount": "359",
        "invoiceLineProperty": "0",
        "favouredPolicyFlag": "0",
        "deduction": "0",
        "zeroRateFlag": "0"
      }
    ]
  }
}
EOF
)
fi

echo ""
echo "【请求Body】"
echo "$BODY" | python3 -m json.tool 2>/dev/null || echo "$BODY"
echo ""
echo "【发送请求...】"
echo ""

# 发送请求
curl -v -X POST "$URL" \
  -H "Content-Type: application/json;charset=UTF-8" \
  -H "X-Nuonuo-Sign: $SIGN" \
  -H "accessToken: $ACCESS_TOKEN" \
  -H "userTax: $TAX_NUM" \
  -H "method: nuonuo.OpeMplatform.requestBillingNew" \
  -d "$BODY" 2>&1

echo ""
echo "========================================"
echo "测试完成"
echo "========================================"
