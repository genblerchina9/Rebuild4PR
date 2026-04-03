package com.mallmanagesystem.voucher.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.mallmanagesystem.voucher.adapter.ErpAdapter;
import com.mallmanagesystem.voucher.adapter.ErpAdapterFactory;
import com.mallmanagesystem.voucher.core.entity.VcVoucherDef;
import com.mallmanagesystem.voucher.core.entity.VcVoucherRecord;
import com.mallmanagesystem.voucher.core.entity.VcVoucherUploadDetail;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherRecordMapper;
import com.mallmanagesystem.voucher.core.mapper.VcVoucherUploadDetailMapper;
import com.mallmanagesystem.voucher.core.model.ErpPushResult;
import com.mallmanagesystem.voucher.core.service.IVoucherRecordService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * 凭证记录Service实现
 *
 * @author system
 * @since 2026-04-01
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VoucherRecordServiceImpl extends ServiceImpl<VcVoucherRecordMapper, VcVoucherRecord>
        implements IVoucherRecordService {

    private final VcVoucherRecordMapper voucherRecordMapper;
    private final VcVoucherUploadDetailMapper uploadDetailMapper;
    private final ErpAdapterFactory adapterFactory;
    private final VoucherDefServiceImpl voucherDefServiceImpl;

    @Override
    public IPage<VcVoucherRecord> getPage(Page<VcVoucherRecord> page, Long voucherId, String status,
                                           String startDate, String endDate, String erpType) {
        long current = page.getCurrent();
        long size = page.getSize();
        long total = voucherRecordMapper.selectPageCount(voucherId, status, startDate, endDate, erpType);

        List<VcVoucherRecord> records;
        long offset = (current - 1) * size;
        if (offset >= total) {
            records = new ArrayList<VcVoucherRecord>();
        } else {
            records = voucherRecordMapper.selectPageList(voucherId, status, startDate, endDate, erpType);
            long fromIndex = offset;
            long toIndex = Math.min(offset + size, total);
            if (fromIndex < records.size()) {
                records = records.subList((int) fromIndex, (int) toIndex);
            } else {
                records = new ArrayList<VcVoucherRecord>();
            }
        }

        page.setRecords(records);
        page.setTotal(total);
        return page;
    }

    @Override
    public Map<String, Object> getRecordDetail(Long id) {
        VcVoucherRecord record = this.getById(id);
        if (record == null) {
            throw new RuntimeException("凭证记录不存在，ID：" + id);
        }

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("record", record);

        // 解压并解析XML内容
        String xmlContent = decompressXml(record.getFileContent());
        result.put("xmlContent", xmlContent != null ? xmlContent : "");

        // 查询关联的凭证定义名称
        String voucherName = "";
        if (record.getVoucherId() != null) {
            VcVoucherDef def = voucherDefServiceImpl.getById(record.getVoucherId());
            voucherName = def != null ? def.getName() : "";
        }
        result.put("voucherName", voucherName);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reupload(Long id) {
        VcVoucherRecord record = this.getById(id);
        if (record == null) {
            throw new RuntimeException("凭证记录不存在，ID：" + id);
        }

        // 解压XML内容
        String xmlContent = decompressXml(record.getFileContent());
        if (xmlContent == null || xmlContent.isEmpty()) {
            throw new RuntimeException("凭证文件内容为空");
        }

        // 分组凭证检测
        if (record.getVoucherId() != null) {
            VcVoucherDef def = voucherDefServiceImpl.getById(record.getVoucherId());
            if (def != null && def.getGroupField() != null && !def.getGroupField().isEmpty()) {
                throw new RuntimeException("分组凭证请使用分组上传接口");
            }
        }

        ErpAdapter adapter = adapterFactory.getAdapter(record.getErpType());
        try {
            record.setStatus("PROCESSING");
            this.updateById(record);
            ErpPushResult pushResult = adapter.push(xmlContent);
            if (pushResult.isSuccess()) {
                record.setStatus("SUCCESS");
                record.setUploadFlag("1");
                record.setErrorMessage(null);
            } else {
                record.setStatus("FAILED");
                record.setErrorMessage(pushResult.getMessage());
            }
            this.updateById(record);
            log.info("重新上传凭证完成，recordId={}，状态={}", id, record.getStatus());
        } catch (Exception e) {
            record.setStatus("FAILED");
            record.setErrorMessage("重新上传异常：" + e.getMessage());
            this.updateById(record);
            log.error("重新上传凭证失败,recordId=" + id, e);
            throw new RuntimeException("重新上传凭证失败：" + e.getMessage());
        }
    }

    @Override
    public List<VcVoucherUploadDetail> getGroupDetails(Long recordId) {
        return uploadDetailMapper.selectList(
                new LambdaQueryWrapper<VcVoucherUploadDetail>()
                        .eq(VcVoucherUploadDetail::getRecordId, recordId)
                        .orderByAsc(VcVoucherUploadDetail::getId));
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
            log.warn("解压XML失败，可能未压缩，直接返回原文");
            return compressed;
        }
    }
}
