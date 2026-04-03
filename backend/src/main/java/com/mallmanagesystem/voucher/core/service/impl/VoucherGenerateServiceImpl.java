package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mallmanagesystem.voucher.adapter.ErpAdapter;
import com.mallmanagesystem.voucher.adapter.ErpAdapterFactory;
import com.mallmanagesystem.voucher.core.entity.*;
import com.mallmanagesystem.voucher.core.mapper.*;
import com.mallmanagesystem.voucher.core.model.*;
import com.mallmanagesystem.voucher.core.service.IVoucherGenerateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 凭证生成引擎Service实现
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherGenerateServiceImpl implements IVoucherGenerateService {

    private final VcVoucherRecordMapper voucherRecordMapper;
    private final VcVoucherDefMapper voucherDefMapper;
    private final VcEntryDefMapper entryDefMapper;
    private final VcEntryFieldDefMapper entryFieldDefMapper;
    private final VcEntryParamMapper entryParamMapper;
    private final VcFieldDefMapper fieldDefMapper;
    private final VcVoucherUploadDetailMapper uploadDetailMapper;
    private final ErpAdapterFactory adapterFactory;
    private final JdbcTemplate jdbcTemplate;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public VoucherData previewVoucher(Long voucherDefId, Map<String, Object> params) {
        return doGenerate(voucherDefId, params, false, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VoucherData generateVoucher(Long voucherDefId, Map<String, Object> params, boolean upload) {
        return doGenerate(voucherDefId, params, upload, true);
    }

    /**
     * 核心方法：生成凭证数据
     */
    private VoucherData doGenerate(Long voucherDefId, Map<String, Object> params, boolean upload, boolean save) {
        VcVoucherDef voucherDef = getVoucherDef(voucherDefId);

        // 0. 加载分录参数（数据库配置的默认参数）与运行时参数合并
        Map<String, Object> mergedParams = mergeWithEntryParams(voucherDefId, params);

        // 1. 构建凭证头
        VoucherHeader header = buildHeader(voucherDef, mergedParams);

        // 2. 获取分录定义
        List<VcEntryDef> entryDefs = entryDefMapper.selectList(
                new LambdaQueryWrapper<VcEntryDef>()
                        .eq(VcEntryDef::getVoucherId, voucherDefId)
                        .eq(VcEntryDef::getDeleted, 0)
                        .orderByAsc(VcEntryDef::getEntryInx));

        // 3. 执行SQL参数替换并构建分录
        List<VoucherEntry> entries = new ArrayList<VoucherEntry>();
        for (VcEntryDef entryDef : entryDefs) {
            List<VoucherEntry> built = buildEntriesFromDef(entryDef, voucherDef, mergedParams);
            entries.addAll(built);
        }

        // 4. 组装VoucherData
        VoucherData voucherData = new VoucherData();
        voucherData.setHeader(header);
        voucherData.setEntries(entries);
        voucherData.setVoucherDefId(voucherDefId);
        voucherData.setVoucherDefName(voucherDef.getName());
        voucherData.setErpType(voucherDef.getErpType());

        // 4.5 加载字段定义，供Adapter格式化时使用
        List<VcFieldDef> fieldDefs = fieldDefMapper.selectList(
                new LambdaQueryWrapper<VcFieldDef>()
                        .eq(VcFieldDef::getErpType, voucherDef.getErpType())
                        .orderByAsc(VcFieldDef::getSeq));
        voucherData.setFieldDefs(fieldDefs);

        // 5. 借贷平衡校验
        BigDecimal debitTotal = BigDecimal.ZERO;
        BigDecimal creditTotal = BigDecimal.ZERO;
        for (VoucherEntry entry : entries) {
            if (entry.getDebitAmount() != null) {
                debitTotal = debitTotal.add(entry.getDebitAmount());
            }
            if (entry.getCreditAmount() != null) {
                creditTotal = creditTotal.add(entry.getCreditAmount());
            }
        }
        if (debitTotal.compareTo(creditTotal) != 0) {
            throw new RuntimeException("借贷不平衡！借方=" + debitTotal
                    + "，贷方=" + creditTotal + "，差额=" + debitTotal.subtract(creditTotal));
        }

        // 6. 格式化为ERP报文
        ErpAdapter adapter = adapterFactory.getAdapter(voucherDef.getErpType());
        String formatted = adapter.formatVoucher(voucherData);

        // 7. 保存记录
        if (save) {
            VcVoucherRecord record = new VcVoucherRecord();
            record.setVoucherId(voucherDefId);
            record.setErpType(voucherDef.getErpType());
            record.setVoucherDate(params.get("pDate") != null ?
                    LocalDate.parse(params.get("pDate").toString(), DATE_FMT).atStartOfDay() : LocalDateTime.now());
            record.setInputDate(LocalDateTime.now());
            record.setStatus("PREVIEW");
            record.setFileContent(compressXml(formatted));
            record.setVoucherSummary("借方:" + debitTotal + " 贷方:" + creditTotal);
            record.setDeleted(0);

            if (upload) {
                record.setStatus("PROCESSING");
                voucherRecordMapper.insert(record);
                try {
                    ErpPushResult pushResult = adapter.push(formatted);
                    if (pushResult.isSuccess()) {
                        record.setStatus("SUCCESS");
                        record.setUploadFlag("1");
                        record.setVoucherNo(pushResult.getErpVoucherNo());
                    } else {
                        record.setStatus("FAILED");
                        record.setErrorMessage(pushResult.getMessage());
                    }
                } catch (Exception e) {
                    record.setStatus("FAILED");
                    record.setErrorMessage("上传异常：" + e.getMessage());
                }
                voucherRecordMapper.updateById(record);
            } else {
                voucherRecordMapper.insert(record);
            }
            log.info("保存凭证记录, ID={}, status={}", record.getId(), record.getStatus());
        }

        return voucherData;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void uploadToErp(Long recordId) {
        VcVoucherRecord record = voucherRecordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("凭证记录不存在，ID：" + recordId);
        }
        String xmlContent = decompressXml(record.getFileContent());
        if (xmlContent == null || xmlContent.isEmpty()) {
            throw new RuntimeException("凭证文件内容为空，无法上传");
        }
        ErpAdapter adapter = adapterFactory.getAdapter(record.getErpType());
        try {
            record.setStatus("PROCESSING");
            voucherRecordMapper.updateById(record);
            ErpPushResult pushResult = adapter.push(xmlContent);
            if (pushResult.isSuccess()) {
                record.setStatus("SUCCESS");
                record.setUploadFlag("1");
                record.setVoucherNo(pushResult.getErpVoucherNo());
                record.setErrorMessage(null);
            } else {
                record.setStatus("FAILED");
                record.setErrorMessage(pushResult.getMessage());
            }
            voucherRecordMapper.updateById(record);
            log.info("上传凭证到ERP完成, recordId={}, status={}", recordId, record.getStatus());
        } catch (Exception e) {
            record.setStatus("FAILED");
            record.setErrorMessage(e.getMessage());
            voucherRecordMapper.updateById(record);
            log.error("上传凭证到ERP失败, recordId=" + recordId, e);
            throw new RuntimeException("上传凭证到ERP失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUploadGrouped(Long recordId) {
        VcVoucherRecord record = voucherRecordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("凭证记录不存在，ID：" + recordId);
        }
        VcVoucherDef voucherDef = getVoucherDef(record.getVoucherId());
        String groupField = voucherDef.getGroupField();
        if (groupField == null || groupField.isEmpty()) {
            uploadToErp(recordId);
            return;
        }

        // 解析已有XML中的分录数据，按分组字段值拆分
        String xmlContent = decompressXml(record.getFileContent());
        VoucherData fullData = parseXmlToVoucherData(xmlContent, record, voucherDef);

        Map<String, List<VoucherEntry>> groupedEntries = new LinkedHashMap<String, List<VoucherEntry>>();
        for (VoucherEntry entry : fullData.getEntries()) {
            String gv = entry.getGroupFieldValue() != null ? entry.getGroupFieldValue() : "DEFAULT";
            if (!groupedEntries.containsKey(gv)) {
                groupedEntries.put(gv, new ArrayList<VoucherEntry>());
            }
            groupedEntries.get(gv).add(entry);
        }

        // 校验每组借贷平衡
        for (Map.Entry<String, List<VoucherEntry>> groupEntry : groupedEntries.entrySet()) {
            BigDecimal debitTotal = BigDecimal.ZERO;
            BigDecimal creditTotal = BigDecimal.ZERO;
            for (VoucherEntry ve : groupEntry.getValue()) {
                debitTotal = debitTotal.add(ve.getDebitAmount() != null ? ve.getDebitAmount() : BigDecimal.ZERO);
                creditTotal = creditTotal.add(ve.getCreditAmount() != null ? ve.getCreditAmount() : BigDecimal.ZERO);
            }
            if (debitTotal.compareTo(creditTotal) != 0) {
                throw new RuntimeException("分组[" + groupEntry.getKey() + "]借贷不平衡！借方=" + debitTotal
                        + "，贷方=" + creditTotal);
            }
        }

        // 删除旧明细
        uploadDetailMapper.delete(
                new LambdaQueryWrapper<VcVoucherUploadDetail>()
                        .eq(VcVoucherUploadDetail::getRecordId, recordId));

        // 逐组上传
        ErpAdapter adapter = adapterFactory.getAdapter(record.getErpType());
        for (Map.Entry<String, List<VoucherEntry>> groupEntry : groupedEntries.entrySet()) {
            VcVoucherUploadDetail detail = new VcVoucherUploadDetail();
            detail.setRecordId(recordId);
            detail.setGroupValue(groupEntry.getKey());
            detail.setItemCount(groupEntry.getValue().size());
            detail.setStatus("PENDING");
            detail.setDeleted(0);

            BigDecimal debitTotal = BigDecimal.ZERO;
            BigDecimal creditTotal = BigDecimal.ZERO;
            for (VoucherEntry ve : groupEntry.getValue()) {
                debitTotal = debitTotal.add(ve.getDebitAmount() != null ? ve.getDebitAmount() : BigDecimal.ZERO);
                creditTotal = creditTotal.add(ve.getCreditAmount() != null ? ve.getCreditAmount() : BigDecimal.ZERO);
            }
            detail.setDebitAmount(debitTotal);
            detail.setCreditAmount(creditTotal);

            // 构建分组VoucherData并格式化
            VoucherData groupData = new VoucherData();
            groupData.setHeader(fullData.getHeader());
            groupData.setVoucherDefId(fullData.getVoucherDefId());
            groupData.setVoucherDefName(fullData.getVoucherDefName());
            groupData.setErpType(fullData.getErpType());
            groupData.setEntries(groupEntry.getValue());

            try {
                String formatted = adapter.formatVoucher(groupData);
                detail.setFileContent(compressXml(formatted));

                ErpPushResult pushResult = adapter.push(formatted);
                if (pushResult.isSuccess()) {
                    detail.setStatus("SUCCESS");
                    detail.setErpVoucherNo(pushResult.getErpVoucherNo());
                } else {
                    detail.setStatus("FAILED");
                    detail.setErrorMessage(pushResult.getMessage());
                }
            } catch (Exception e) {
                detail.setStatus("FAILED");
                detail.setErrorMessage("上传异常：" + e.getMessage());
                log.error("分组上传失败, groupValue=" + groupEntry.getKey(), e);
            }

            uploadDetailMapper.insert(detail);
        }

        // 更新主记录状态
        long failCount = uploadDetailMapper.selectCount(
                new LambdaQueryWrapper<VcVoucherUploadDetail>()
                        .eq(VcVoucherUploadDetail::getRecordId, recordId)
                        .eq(VcVoucherUploadDetail::getStatus, "FAILED"));
        if (failCount > 0) {
            record.setStatus("PARTIAL");
        } else {
            record.setStatus("SUCCESS");
            record.setUploadFlag("1");
        }
        voucherRecordMapper.updateById(record);
        log.info("分组上传完成, recordId={}, status={}", recordId, record.getStatus());
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 加载数据库配置的分录参数，与运行时参数合并
     * 运行时参数优先级高于数据库默认值
     */
    private Map<String, Object> mergeWithEntryParams(Long voucherDefId, Map<String, Object> runtimeParams) {
        Map<String, Object> merged = new HashMap<String, Object>();

        // 1. 加载该凭证定义的所有分录参数
        List<VcEntryParam> dbParams = entryParamMapper.selectList(
                new LambdaQueryWrapper<VcEntryParam>()
                        .eq(VcEntryParam::getVoucherId, voucherDefId)
                        .eq(VcEntryParam::getDeleted, 0)
                        .orderByAsc(VcEntryParam::getInx));

        // 2. 先放入数据库默认参数值
        for (VcEntryParam param : dbParams) {
            if (param.getParamValue() != null && !param.getParamValue().isEmpty()) {
                merged.put(param.getParamName(), param.getParamValue());
            }
        }

        // 3. 运行时参数覆盖默认值
        if (runtimeParams != null) {
            merged.putAll(runtimeParams);
        }

        return merged;
    }

    private VcVoucherDef getVoucherDef(Long voucherDefId) {
        VcVoucherDef def = voucherDefMapper.selectById(voucherDefId);
        if (def == null) {
            throw new RuntimeException("凭证定义不存在，ID：" + voucherDefId);
        }
        return def;
    }

    /**
     * 构建凭证头
     */
    private VoucherHeader buildHeader(VcVoucherDef voucherDef, Map<String, Object> params) {
        VoucherHeader header = new VoucherHeader();
        Object pDate = params.get("pDate");
        if (pDate != null) {
            header.setVoucherDate(pDate.toString());
        } else {
            header.setVoucherDate(LocalDate.now().format(DATE_FMT));
        }
        Object pOU = params.get("pOU");
        if (pOU != null) {
            header.setOuCode(pOU.toString());
        }
        Object pOUName = params.get("pOUName");
        if (pOUName != null) {
            header.setOuName(pOUName.toString());
        }
        header.setMaker(params.get("pMaker") != null ? params.get("pMaker").toString() : "system");
        header.setVoucherKind("记");
        return header;
    }

    /**
     * 根据分录定义构建分录条目（执行SQL参数替换引擎）
     */
    private List<VoucherEntry> buildEntriesFromDef(VcEntryDef entryDef, VcVoucherDef voucherDef,
                                                    Map<String, Object> params) {
        List<VoucherEntry> result = new ArrayList<VoucherEntry>();
        String vcSql = entryDef.getVcSql();
        if (vcSql == null || vcSql.trim().isEmpty()) {
            // 无SQL时生成空分录
            VoucherEntry entry = new VoucherEntry();
            entry.setDetailIndex(entryDef.getEntryInx());
            entry.setSubjectCode(entryDef.getSubject());
            entry.setSummary(entryDef.getSummary());
            entry.setDebitAmount(BigDecimal.ZERO);
            entry.setCreditAmount(BigDecimal.ZERO);
            result.add(entry);
            return result;
        }

        // SQL参数替换
        String resolvedSql = resolveSqlParams(vcSql, params);

        // 执行SQL查询
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(resolvedSql);
            int idx = entryDef.getEntryInx();
            for (Map<String, Object> row : rows) {
                VoucherEntry entry = new VoucherEntry();
                entry.setDetailIndex(idx++);
                entry.setSubjectCode(getStringValue(row, "subject_code", entryDef.getSubject()));
                entry.setSubjectName(getStringValue(row, "subject_name", null));
                entry.setSummary(getStringValue(row, "summary", entryDef.getSummary()));
                entry.setGroupFieldValue(getStringValue(row, "group_value", null));

                BigDecimal amount = getBigDecimalValue(row, "amount", BigDecimal.ZERO);
                if (entryDef.getDebitCredit() != null && entryDef.getDebitCredit() == 0) {
                    entry.setDebitAmount(amount);
                    entry.setCreditAmount(BigDecimal.ZERO);
                } else {
                    entry.setDebitAmount(BigDecimal.ZERO);
                    entry.setCreditAmount(amount);
                }
                result.add(entry);
            }
        } catch (Exception e) {
            log.error("执行分录SQL失败, entryDefId={}, sql={}", entryDef.getId(), resolvedSql, e);
            throw new RuntimeException("分录SQL执行失败：" + e.getMessage());
        }

        return result;
    }

    /**
     * SQL参数替换引擎
     * 将模板中的 {paramName} 替换为实际值
     */
    private String resolveSqlParams(String sql, Map<String, Object> params) {
        if (sql == null || params == null) {
            return sql;
        }
        String result = sql;
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }
        return result;
    }

    /**
     * 从数据库行中获取字符串值
     */
    private String getStringValue(Map<String, Object> row, String key, String defaultValue) {
        Object val = row.get(key);
        if (val == null) {
            val = row.get(key.toUpperCase());
        }
        return val != null ? val.toString() : defaultValue;
    }

    /**
     * 从数据库行中获取BigDecimal值
     */
    private BigDecimal getBigDecimalValue(Map<String, Object> row, String key, BigDecimal defaultValue) {
        Object val = row.get(key);
        if (val == null) {
            val = row.get(key.toUpperCase());
        }
        if (val == null) {
            return defaultValue;
        }
        if (val instanceof BigDecimal) {
            return (BigDecimal) val;
        }
        try {
            return new BigDecimal(val.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * 解析XML内容为VoucherData
     */
    private VoucherData parseXmlToVoucherData(String xmlContent, VcVoucherRecord record, VcVoucherDef voucherDef) {
        VoucherData data = new VoucherData();
        VoucherHeader header = new VoucherHeader();
        if (record.getVoucherDate() != null) {
            header.setVoucherDate(record.getVoucherDate().format(DATE_FMT));
        }
        data.setHeader(header);
        data.setErpType(record.getErpType());
        data.setVoucherDefId(record.getVoucherId());
        data.setVoucherDefName(voucherDef.getName());
        // 分录由XML解析获取（简化处理，实际应解析XML中的details节点）
        data.setEntries(new ArrayList<VoucherEntry>());
        return data;
    }

    /**
     * GZIP压缩XML并Base64编码
     */
    private String compressXml(String xml) {
        if (xml == null || xml.isEmpty()) {
            return null;
        }
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            GZIPOutputStream gzip = new GZIPOutputStream(bos);
            gzip.write(xml.getBytes(StandardCharsets.UTF_8));
            gzip.close();
            return Base64.getEncoder().encodeToString(bos.toByteArray());
        } catch (Exception e) {
            log.error("压缩XML失败", e);
            return xml;
        }
    }

    /**
     * 解压GZIP+Base64的XML内容
     */
    private String decompressXml(String compressed) {
        if (compressed == null || compressed.isEmpty()) {
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(compressed);
            ByteArrayInputStream bis = new ByteArrayInputStream(bytes);
            GZIPInputStream gzip = new GZIPInputStream(bis);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = gzip.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
            gzip.close();
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            // 可能未压缩，直接返回原文
            log.warn("解压XML失败，可能未压缩，直接返回原文");
            return compressed;
        }
    }
}
