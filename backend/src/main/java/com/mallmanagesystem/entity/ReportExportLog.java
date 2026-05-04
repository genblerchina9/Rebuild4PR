package com.mallmanagesystem.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("report_export_log")
public class ReportExportLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("report_id")
    private String reportId;

    @TableField("filter_json")
    private String filterJson;

    @TableField("export_format")
    private String exportFormat;

    @TableField("row_count")
    private Integer rowCount;

    @TableField("exported_by")
    private String exportedBy;

    @TableField("exported_time")
    private LocalDateTime exportedTime;

    @TableField("client_ip")
    private String clientIp;
}
