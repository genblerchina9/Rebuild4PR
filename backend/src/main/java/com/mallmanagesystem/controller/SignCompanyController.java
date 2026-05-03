package com.mallmanagesystem.controller;

import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.entity.SysSignCompany;
import com.mallmanagesystem.service.ISysSignCompanyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 收费主体Controller
 */
@Slf4j
@RestController
@RequestMapping("/sign-company")
@RequiredArgsConstructor
@Validated
public class SignCompanyController {

    private final ISysSignCompanyService sysSignCompanyService;

    /**
     * 按组织ID查询收费主体列表
     */
    @GetMapping("/list")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysSignCompany>> getList(@RequestParam(required = false) Long orgId) {
        try {
            if (orgId != null) {
                return Result.success(sysSignCompanyService.getByOrgId(orgId));
            }
            return Result.success(sysSignCompanyService.list());
        } catch (Exception e) {
            log.error("查询收费主体列表失败, orgId: {}", orgId, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 查询当前用户可用的收费主体（组织链上的所有收费主体）
     */
    @GetMapping("/available")
    @PreAuthorize("hasAuthority('system:org:list')")
    public Result<List<SysSignCompany>> getAvailable() {
        try {
            List<SysSignCompany> list = sysSignCompanyService.getAvailableForCurrentUser();
            return Result.success(list);
        } catch (Exception e) {
            log.error("查询可用收费主体失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 收费主体详情
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('system:org:query')")
    public Result<SysSignCompany> getById(@PathVariable @NotNull Long id) {
        try {
            SysSignCompany company = sysSignCompanyService.getById(id);
            if (company == null || company.getDeleted() == 1) {
                return Result.error("收费主体不存在");
            }
            return Result.success(company);
        } catch (Exception e) {
            log.error("查询收费主体详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建收费主体
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('system:org:add')")
    public Result<Void> create(@RequestBody SysSignCompany signCompany) {
        try {
            boolean result = sysSignCompanyService.createSignCompany(signCompany);
            if (result) {
                return Result.success();
            } else {
                return Result.error("创建收费主体失败");
            }
        } catch (Exception e) {
            log.error("创建收费主体失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新收费主体
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('system:org:edit')")
    public Result<Void> update(@RequestBody SysSignCompany signCompany) {
        try {
            boolean result = sysSignCompanyService.updateSignCompany(signCompany);
            if (result) {
                return Result.success();
            } else {
                return Result.error("更新收费主体失败");
            }
        } catch (Exception e) {
            log.error("更新收费主体失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除收费主体
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:org:remove')")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            boolean result = sysSignCompanyService.deleteSignCompany(id);
            if (result) {
                return Result.success();
            } else {
                return Result.error("删除收费主体失败");
            }
        } catch (Exception e) {
            log.error("删除收费主体失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }
}
