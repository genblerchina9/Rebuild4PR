package com.mallmanagesystem.voucher.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mallmanagesystem.annotation.Log;
import com.mallmanagesystem.common.Result;
import com.mallmanagesystem.voucher.core.entity.VcEntryDef;
import com.mallmanagesystem.voucher.core.entity.VcVoucherAuth;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.service.IVoucherAuthService;
import com.mallmanagesystem.voucher.core.service.IVoucherDefService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * 凭证定义管理控制器
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@RestController
@RequestMapping("/finance/voucher-def")
@RequiredArgsConstructor
@Validated
public class VoucherDefController {

    private final IVoucherDefService voucherDefService;
    private final IVoucherAuthService voucherAuthService;

    /**
     * 分页查询凭证定义列表
     */
    @GetMapping("/page")
    @PreAuthorize("hasAuthority('finance:voucherDef:list')")
    public Result<IPage<VcVoucherDef>> getPage(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String erpType,
            @RequestParam(required = false) Integer status) {
        try {
            Page<VcVoucherDef> pageParam = new Page<>(page, size);
            IPage<VcVoucherDef> result = voucherDefService.getPage(pageParam, name, erpType, status);
            return Result.success(result);
        } catch (Exception e) {
            log.error("分页查询凭证定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取凭证定义详情（含分录定义、字段定义、参数）
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:voucherDef:query')")
    public Result<Map<String, Object>> getDetail(@PathVariable @NotNull Long id) {
        try {
            Map<String, Object> detail = voucherDefService.getDetail(id);
            if (detail == null) {
                return Result.error("凭证定义不存在");
            }
            return Result.success(detail);
        } catch (Exception e) {
            log.error("获取凭证定义详情失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 创建凭证定义（含分录定义）
     */
    @PostMapping("/create")
    @PreAuthorize("hasAuthority('finance:voucherDef:add')")
    @Log(module = "凭证定义", function = "创建凭证", description = "创建凭证定义",
         businessType = Log.BusinessType.INSERT, operationType = "ADD")
    public Result<Void> create(@RequestBody Map<String, Object> body) {
        try {
            VcVoucherDef def = buildVoucherDef(body);
            List<VcEntryDef> entries = buildEntryDefs(body);
            voucherDefService.createVoucherDef(def, entries);
            return Result.success();
        } catch (Exception e) {
            log.error("创建凭证定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 修改凭证定义（主子表，先删后插）
     */
    @PutMapping("/update")
    @PreAuthorize("hasAuthority('finance:voucherDef:edit')")
    @Log(module = "凭证定义", function = "修改凭证", description = "修改凭证定义",
         businessType = Log.BusinessType.UPDATE, operationType = "UPDATE")
    public Result<Void> update(@RequestBody Map<String, Object> body) {
        try {
            VcVoucherDef def = buildVoucherDef(body);
            List<VcEntryDef> entries = buildEntryDefs(body);
            voucherDefService.updateVoucherDef(def, entries);
            return Result.success();
        } catch (Exception e) {
            log.error("修改凭证定义失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除凭证定义（物理删除，含子表）
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('finance:voucherDef:delete')")
    @Log(module = "凭证定义", function = "删除凭证", description = "删除凭证定义",
         businessType = Log.BusinessType.DELETE, operationType = "DELETE")
    public Result<Void> delete(@PathVariable @NotNull Long id) {
        try {
            voucherDefService.deleteVoucherDef(id);
            return Result.success();
        } catch (Exception e) {
            log.error("删除凭证定义失败, id: {}", id, e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 从请求体构建VcVoucherDef
     * TODO: 后续替换为DTO参数接收
     */
    @SuppressWarnings("unchecked")
    private VcVoucherDef buildVoucherDef(Map<String, Object> body) {
        VcVoucherDef def = new VcVoucherDef();
        if (body.get("id") != null) {
            def.setId(Long.valueOf(body.get("id").toString()));
        }
        def.setName((String) body.get("name"));
        if (body.get("type") != null) {
            def.setType(Integer.valueOf(body.get("type").toString()));
        }
        def.setErpType((String) body.get("erpType"));
        def.setHSql((String) body.get("hSql"));
        if (body.get("autoCast") != null) {
            def.setAutoCast(Integer.valueOf(body.get("autoCast").toString()));
        }
        if (body.get("castDay") != null) {
            def.setCastDay(Integer.valueOf(body.get("castDay").toString()));
        }
        if (body.get("castHour") != null) {
            def.setCastHour(Integer.valueOf(body.get("castHour").toString()));
        }
        if (body.get("channelId") != null) {
            def.setChannelId(Long.valueOf(body.get("channelId").toString()));
        }
        def.setIllustration((String) body.get("illustration"));
        if (body.get("status") != null) {
            def.setStatus(Integer.valueOf(body.get("status").toString()));
        }
        def.setGroupField((String) body.get("groupField"));
        def.setRemark((String) body.get("remark"));
        return def;
    }

    /**
     * 从请求体构建分录定义列表
     * TODO: 后续替换为DTO参数接收
     */
    @SuppressWarnings("unchecked")
    private List<VcEntryDef> buildEntryDefs(Map<String, Object> body) {
        Object entriesObj = body.get("entries");
        if (entriesObj instanceof List) {
            List<Map<String, Object>> entriesRaw = (List<Map<String, Object>>) entriesObj;
            java.util.ArrayList<VcEntryDef> entries = new java.util.ArrayList<>();
            for (Map<String, Object> entryMap : entriesRaw) {
                VcEntryDef entry = new VcEntryDef();
                if (entryMap.get("id") != null) {
                    entry.setId(Long.valueOf(entryMap.get("id").toString()));
                }
                if (entryMap.get("entryInx") != null) {
                    entry.setEntryInx(Integer.valueOf(entryMap.get("entryInx").toString()));
                }
                entry.setEntryName((String) entryMap.get("entryName"));
                if (entryMap.get("debitCredit") != null) {
                    entry.setDebitCredit(Integer.valueOf(entryMap.get("debitCredit").toString()));
                }
                entry.setSubject((String) entryMap.get("subject"));
                entry.setSummary((String) entryMap.get("summary"));
                entry.setVcSql((String) entryMap.get("vcSql"));
                entry.setSqlType((String) entryMap.get("sqlType"));
                entries.add(entry);
            }
            return entries;
        }
        return new java.util.ArrayList<>();
    }
}
