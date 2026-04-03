package com.mallmanagesystem.voucher.controller;

import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.entity.VcVoucherAuth;
import com.mallmanagesystem.voucher.core.service.IVoucherAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 凭证操作权限管理控制器
 * 管理凭证定义的操作授权（哪些用户可以操作哪些凭证）
 */
@Slf4j
@RestController
@RequestMapping("/finance/voucher-auth")
@RequiredArgsConstructor
@Validated
public class VoucherAuthController {

    private final IVoucherAuthService voucherAuthService;

    /**
     * 查询某凭证定义的授权用户列表
     */
    @GetMapping("/list/{voucherId}")
    @PreAuthorize("hasAuthority('finance:voucherDef:query')")
    public Result<List<VcVoucherAuth>> listByVoucherId(@PathVariable @NotNull Long voucherId) {
        try {
            List<VcVoucherAuth> list = voucherAuthService.getByVoucherId(voucherId);
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询凭证授权列表失败, voucherId: {}", voucherId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询当前用户有权限的凭证定义ID列表
     */
    @GetMapping("/my-vouchers")
    @PreAuthorize("hasAuthority('finance:voucherDef:list')")
    public Result<List<Long>> myVouchers(@RequestParam @NotNull Long userId) {
        try {
            List<Long> ids = voucherAuthService.getVoucherIdsByUserId(userId);
            return Result.success(ids);
        } catch (Exception e) {
            log.error("查询我的凭证权限失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 批量设置凭证定义的授权用户（先删后插）
     */
    @SuppressWarnings("unchecked")
    @PostMapping("/batch-save")
    @PreAuthorize("hasAuthority('finance:voucherDef:edit')")
    @Log(module = "凭证权限", function = "设置凭证权限", description = "批量设置凭证操作权限",
         businessType = Log.BusinessType.GRANT, operationType = "GRANT")
    public Result<Void> batchSave(@RequestBody Map<String, Object> body) {
        try {
            Long voucherId = Long.valueOf(body.get("voucherId").toString());
            List<Map<String, Object>> authListRaw = (List<Map<String, Object>>) body.get("authList");
            List<VcVoucherAuth> authList = new ArrayList<VcVoucherAuth>();
            if (authListRaw != null) {
                for (Map<String, Object> map : authListRaw) {
                    VcVoucherAuth auth = new VcVoucherAuth();
                    if (map.get("userId") != null) {
                        auth.setUserId(Long.valueOf(map.get("userId").toString()));
                    }
                    auth.setUserName((String) map.get("userName"));
                    authList.add(auth);
                }
            }
            voucherAuthService.batchSaveAuth(voucherId, authList);
            return Result.success();
        } catch (Exception e) {
            log.error("批量设置凭证授权失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除某凭证定义的所有授权
     */
    @DeleteMapping("/voucher/{voucherId}")
    @PreAuthorize("hasAuthority('finance:voucherDef:delete')")
    @Log(module = "凭证权限", function = "清除凭证权限", description = "删除凭证的所有操作权限",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> deleteByVoucherId(@PathVariable @NotNull Long voucherId) {
        try {
            voucherAuthService.deleteByVoucherId(voucherId);
            return Result.success();
        } catch (Exception e) {
            log.error("删除凭证授权失败, voucherId: {}", voucherId, e);
            return Result.error(e.getMessage());
        }
    }
}
