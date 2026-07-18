#!/bin/bash
# ③ API 接口批测 —— demo 环境 http://1.15.233.57:8090
BASE="http://1.15.233.57:8090/api"

echo "============================================================"
echo "API 接口批测 · demo 环境"
echo "============================================================"

echo ""
echo "== 1. 登录 =="
RESP=$(curl -s -X POST "$BASE/auth/login" -H "Content-Type: application/json" -d '{"username":"admin","password":"Alaya@2026","orgId":"1001"}')
echo "登录响应(前300字符): $(echo "$RESP" | head -c 300)"
TOKEN=$(echo "$RESP" | grep -o '"token":"[^"]*"' | head -1 | sed 's/"token":"//;s/"//')
if [ -z "$TOKEN" ]; then
  TOKEN=$(echo "$RESP" | grep -o '"accessToken":"[^"]*"' | head -1 | sed 's/"accessToken":"//;s/"//')
fi
echo "Token: ${TOKEN:0:40}..."

if [ -z "$TOKEN" ]; then
  echo "⚠️ 未拿到 token（可能需要 orgId），尝试取组织列表:"
  curl -s "$BASE/auth/organizations" | head -c 500
  echo ""
  echo "请把北京朝阳店的 orgId 告诉我，我带上重试。"
  exit 1
fi

echo ""
echo "== 2. 未登录访问受保护接口（期望 401）=="
for ep in /system/user/page /bill/page /contract/page; do
  code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 10 "$BASE$ep")
  printf "  %s  %s\n" "$code" "$ep"
done

echo ""
echo "== 3. 带 token 批量查询（期望 200；404=路径不符剔除；500=接口报错重点关注）=="
ENDPOINTS="
/auth/organizations /auth/menus /auth/userInfo
/system/user/page /system/role/page /system/menu/page /system/dept/page /system/dict/page
/asset/building/page /asset/floor/page /asset/shop/page /asset/advertising/page
/merchant/info/page /merchant/brand/page /merchant/intention/page /merchant/policy/page
/contract/page /contract/list /contract/rent/page
/bill/page /bill/list
/payment/plan/page /payment/record/page
/merchant/renovation/page
/workflow/task/page /workflow/process/page
/notification/page
/joint/contract/page
/report/dashboard
"
PASS=0; FAIL404=0; FAIL500=0; OTHER=0
for ep in $ENDPOINTS; do
  code=$(curl -s -o /dev/null -w "%{http_code}" --max-time 10 -H "Authorization: Bearer $TOKEN" "$BASE$ep")
  case "$code" in
    200) PASS=$((PASS+1));;
    404) FAIL404=$((FAIL404+1));;
    500) FAIL500=$((FAIL500+1)); printf "  🔴 %s  %s\n" "$code" "$ep";;
    *) OTHER=$((OTHER+1)); printf "  %s  %s  %s\n" "$code" "$ep" "(非200)";;
  esac
done
echo ""
echo "== 汇总 =="
echo "  200 通过: $PASS"
echo "  404 路径不符(剔除): $FAIL404"
echo "  🔴 500 接口报错: $FAIL500"
echo "  其他(401/403等): $OTHER"
echo "============================================================"
