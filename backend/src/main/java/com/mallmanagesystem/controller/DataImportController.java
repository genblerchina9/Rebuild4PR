package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.AssetShop;
import com.mallmanagesystem.service.IAssetShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据导入控制器（临时使用）
 */
@Slf4j
@RestController
@RequestMapping("/test/data-import")
@RequiredArgsConstructor
public class DataImportController {

    private final IAssetShopService assetShopService;

    @PostMapping("/import-demo-shops")
    public Result<String> importDemoShops() {
        try {
            // 先物理删除所有可能存在的A-F1-开头的数据（包括逻辑删除的）
            assetShopService.getBaseMapper().delete(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AssetShop>()
                    .like("shop_code", "A-F1-")
            );
            log.info("已清空旧的演示数据");

            List<AssetShop> shops = new ArrayList<>();

            // 创建15个示例铺位
            for (int i = 1; i <= 15; i++) {
                AssetShop shop = new AssetShop();
                shop.setShopCode(String.format("A-F1-%03d", i));
                shop.setShopName(String.format("Shop %03d", i));
                shop.setBuildingId(1L);
                shop.setFloorId(1L);
                shop.setShopType("RETAIL");
                shop.setArea(new BigDecimal(100 + i * 10));
                shop.setRentableArea(new BigDecimal(90 + i * 10));

                // 计算位置
                int x = 50 + ((i - 1) % 5) * 150;
                int y = 50 + ((i - 1) / 5) * 200;
                int width = 100 + i * 5;
                int height = 120 + i * 3;
                shop.setPosition(String.format("{\"x\":%d,\"y\":%d,\"width\":%d,\"height\":%d}", x, y, width, height));

                shop.setPlannedBusiness("Retail Business");
                shop.setMinRent(new BigDecimal(15000 + i * 2000));
                shop.setStandardRent(new BigDecimal(20000 + i * 2000));
                shop.setManagementFee(new BigDecimal(1500 + i * 200));

                // 设置状态
                if (i % 4 == 0) {
                    shop.setStatus("AVAILABLE");
                } else if (i == 13) {
                    shop.setStatus("MAINTENANCE");
                } else if (i == 14) {
                    shop.setStatus("RESERVED");
                } else {
                    shop.setStatus("RENTED");
                }

                shop.setSortOrder(i);
                shop.setDeleted(0);  // 明确设置未删除
                shops.add(shop);
            }

            // 批量保存
            int successCount = 0;
            int failCount = 0;
            List<String> errorMessages = new ArrayList<>();
            for (AssetShop shop : shops) {
                try {
                    // 直接使用getBaseMapper().insert()绕过业务验证
                    int result = assetShopService.getBaseMapper().insert(shop);
                    if (result > 0) {
                        successCount++;
                        log.info("成功创建铺位: {}", shop.getShopCode());
                    } else {
                        failCount++;
                        String error = "创建铺位失败: " + shop.getShopCode();
                        log.warn(error);
                        errorMessages.add(error);
                    }
                } catch (Exception e) {
                    failCount++;
                    String error = String.format("创建铺位异常: %s, 错误: %s", shop.getShopCode(), e.getMessage());
                    log.error(error, e);
                    errorMessages.add(error);
                    log.error("异常堆栈", e); // 打印完整堆栈跟踪
                }
            }

            String message = String.format("数据导入完成！成功: %d, 失败: %d", successCount, failCount);
            if (!errorMessages.isEmpty()) {
                message += "\n错误详情: " + String.join("; ", errorMessages);
            }
            log.info(message);
            return Result.success(message);

        } catch (Exception e) {
            log.error("批量导入数据失败", e);
            return Result.error("导入失败: " + e.getMessage());
        }
    }

    @GetMapping("/verify")
    public Result<String> verifyData() {
        try {
            long count = assetShopService.count();
            return Result.success("当前铺位总数: " + count);
        } catch (Exception e) {
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @DeleteMapping("/clear-demo-data")
    public Result<String> clearDemoData() {
        try {
            // 物理删除所有A-F1-开头的测试数据（包括已逻辑删除的）
            assetShopService.getBaseMapper().delete(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<AssetShop>()
                    .like("shop_code", "A-F1-")
            );
            long remainingCount = assetShopService.count();
            return Result.success("演示数据已清空（物理删除）！剩余铺位数: " + remainingCount);
        } catch (Exception e) {
            log.error("清空演示数据失败", e);
            return Result.error("清空失败: " + e.getMessage());
        }
    }
}
