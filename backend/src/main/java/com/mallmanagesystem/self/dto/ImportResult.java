package com.mallmanagesystem.self.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Excel批量导入通用结果DTO
 *
 * @author system
 * @since 2026-05-07
 */
@Data
public class ImportResult {

    private int success = 0;
    private int fail = 0;
    private List<ImportError> errors = new ArrayList<>();

    public void addSuccess() {
        success++;
    }

    public void addError(int row, String msg) {
        fail++;
        errors.add(new ImportError(row, msg));
    }

    @Data
    public static class ImportError {
        private int row;
        private String msg;

        public ImportError(int row, String msg) {
            this.row = row;
            this.msg = msg;
        }
    }
}
