#!/bin/bash

# 批量导入示例铺位数据
# API基础URL
BASE_URL="http://localhost:8092/api"

echo "开始导入示例铺位数据..."

# 铺位1: LV旗舰店
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-001",
    "shopName": "LV旗舰店",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 200.00,
    "rentableArea": 180.00,
    "position": "{\"x\":50,\"y\":50,\"width\":180,\"height\":150}",
    "plannedBusiness": "奢侈品零售",
    "minRent": 50000,
    "standardRent": 60000,
    "managementFee": 5000,
    "status": "RENTED",
    "sortOrder": 1
  }'
echo -e "\n✓ 铺位1已创建"

# 铺位2: GUCCI专柜
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-002",
    "shopName": "GUCCI专柜",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 180.00,
    "rentableArea": 160.00,
    "position": "{\"x\":250,\"y\":50,\"width\":160,\"height\":150}",
    "plannedBusiness": "奢侈品零售",
    "minRent": 45000,
    "standardRent": 55000,
    "managementFee": 4500,
    "status": "RENTED",
    "sortOrder": 2
  }'
echo -e "\n✓ 铺位2已创建"

# 铺位3: CHANEL专卖店
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-003",
    "shopName": "CHANEL专卖店",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 150.00,
    "rentableArea": 130.00,
    "position": "{\"x\":430,\"y\":50,\"width\":130,\"height\":150}",
    "plannedBusiness": "奢侈品零售",
    "minRent": 40000,
    "standardRent": 48000,
    "managementFee": 4000,
    "status": "RENTED",
    "sortOrder": 3
  }'
echo -e "\n✓ 铺位3已创建"

# 铺位4: ZARA旗舰店
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-004",
    "shopName": "ZARA旗舰店",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 300.00,
    "rentableArea": 280.00,
    "position": "{\"x\":50,\"y\":220,\"width\":280,\"height\":180}",
    "plannedBusiness": "快时尚服饰",
    "minRent": 30000,
    "standardRent": 35000,
    "managementFee": 3000,
    "status": "RENTED",
    "sortOrder": 4
  }'
echo -e "\n✓ 铺位4已创建"

# 铺位5: H&M
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-005",
    "shopName": "H&M",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 250.00,
    "rentableArea": 230.00,
    "position": "{\"x\":350,\"y\":220,\"width\":230,\"height\":180}",
    "plannedBusiness": "快时尚服饰",
    "minRent": 25000,
    "standardRent": 30000,
    "managementFee": 2500,
    "status": "AVAILABLE",
    "sortOrder": 5
  }'
echo -e "\n✓ 铺位5已创建"

# 铺位6: UNIQLO优衣库
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-006",
    "shopName": "UNIQLO优衣库",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 280.00,
    "rentableArea": 260.00,
    "position": "{\"x\":600,\"y\":50,\"width\":260,\"height\":350}",
    "plannedBusiness": "休闲服饰",
    "minRent": 28000,
    "standardRent": 33000,
    "managementFee": 2800,
    "status": "RENTED",
    "sortOrder": 6
  }'
echo -e "\n✓ 铺位6已创建"

# 铺位7: Nike旗舰店
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-007",
    "shopName": "Nike旗舰店",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 200.00,
    "rentableArea": 180.00,
    "position": "{\"x\":50,\"y\":420,\"width\":180,\"height\":150}",
    "plannedBusiness": "运动鞋服",
    "minRent": 22000,
    "standardRent": 26000,
    "managementFee": 2200,
    "status": "RENTED",
    "sortOrder": 7
  }'
echo -e "\n✓ 铺位7已创建"

# 铺位8: Adidas专卖店
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-008",
    "shopName": "Adidas专卖店",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 180.00,
    "rentableArea": 160.00,
    "position": "{\"x\":250,\"y\":420,\"width\":160,\"height\":150}",
    "plannedBusiness": "运动鞋服",
    "minRent": 20000,
    "standardRent": 24000,
    "managementFee": 2000,
    "status": "AVAILABLE",
    "sortOrder": 8
  }'
echo -e "\n✓ 铺位8已创建"

# 铺位9: 雅诗兰黛专柜
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-009",
    "shopName": "雅诗兰黛专柜",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 80.00,
    "rentableArea": 70.00,
    "position": "{\"x\":430,\"y\":420,\"width\":70,\"height\":80}",
    "plannedBusiness": "化妆品",
    "minRent": 15000,
    "standardRent": 18000,
    "managementFee": 1500,
    "status": "RENTED",
    "sortOrder": 9
  }'
echo -e "\n✓ 铺位9已创建"

# 铺位10: 兰蔻专柜
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-010",
    "shopName": "兰蔻专柜",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 80.00,
    "rentableArea": 70.00,
    "position": "{\"x\":520,\"y\":420,\"width\":70,\"height\":80}",
    "plannedBusiness": "化妆品",
    "minRent": 14000,
    "standardRent": 17000,
    "managementFee": 1400,
    "status": "RENTED",
    "sortOrder": 10
  }'
echo -e "\n✓ 铺位10已创建"

# 铺位11: 周大福珠宝
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-011",
    "shopName": "周大福珠宝",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 100.00,
    "rentableArea": 90.00,
    "position": "{\"x\":50,\"y\":590,\"width\":90,\"height\":100}",
    "plannedBusiness": "珠宝首饰",
    "minRent": 25000,
    "standardRent": 30000,
    "managementFee": 2500,
    "status": "RENTED",
    "sortOrder": 11
  }'
echo -e "\n✓ 铺位11已创建"

# 铺位12: 潘多拉
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-012",
    "shopName": "潘多拉",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 60.00,
    "rentableArea": 50.00,
    "position": "{\"x\":160,\"y\":590,\"width\":50,\"height\":100}",
    "plannedBusiness": "时尚饰品",
    "minRent": 12000,
    "standardRent": 15000,
    "managementFee": 1200,
    "status": "AVAILABLE",
    "sortOrder": 12
  }'
echo -e "\n✓ 铺位12已创建"

# 铺位13: Apple Store（维护中）
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-013",
    "shopName": "Apple Store",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "RETAIL",
    "area": 250.00,
    "rentableArea": 230.00,
    "position": "{\"x\":230,\"y\":590,\"width\":230,\"height\":100}",
    "plannedBusiness": "数码电子",
    "minRent": 35000,
    "standardRent": 40000,
    "managementFee": 3500,
    "status": "MAINTENANCE",
    "sortOrder": 13
  }'
echo -e "\n✓ 铺位13已创建"

# 铺位14: 星巴克（预留）
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-014",
    "shopName": "星巴克",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "FOOD",
    "area": 120.00,
    "rentableArea": 100.00,
    "position": "{\"x\":480,\"y\":520,\"width\":100,\"height\":120}",
    "plannedBusiness": "咖啡饮品",
    "minRent": 18000,
    "standardRent": 22000,
    "managementFee": 1800,
    "status": "RESERVED",
    "sortOrder": 14
  }'
echo -e "\n✓ 铺位14已创建"

# 铺位15: 喜茶
curl -X POST "${BASE_URL}/asset/shop/create" \
  -H "Content-Type: application/json" \
  -d '{
    "shopCode": "A-F1-015",
    "shopName": "喜茶",
    "buildingId": 1,
    "floorId": 1,
    "shopType": "FOOD",
    "area": 80.00,
    "rentableArea": 70.00,
    "position": "{\"x\":600,\"y\":520,\"width\":70,\"height\":80}",
    "plannedBusiness": "茶饮",
    "minRent": 15000,
    "standardRent": 18000,
    "managementFee": 1500,
    "status": "AVAILABLE",
    "sortOrder": 15
  }'
echo -e "\n✓ 铺位15已创建"

echo -e "\n========================================"
echo "✅ 示例数据导入完成！"
echo "========================================"
echo "已创建15个铺位，分布情况："
echo "  - 奢侈品零售: 3个"
echo "  - 快时尚服饰: 3个"
echo "  - 运动鞋服: 2个"
echo "  - 化妆品: 2个"
echo "  - 珠宝饰品: 2个"
echo "  - 数码电子: 1个"
echo "  - 餐饮: 2个"
echo ""
echo "状态分布："
echo "  - 已租(RENTED): 9个"
echo "  - 可租(AVAILABLE): 4个"
echo "  - 维护中(MAINTENANCE): 1个"
echo "  - 预留(RESERVED): 1个"
echo ""
echo "现在可以访问 http://localhost:3002/asset/index 查看可视化效果！"
