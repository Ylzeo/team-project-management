package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TaskHistoryVO(
        Long id,
        Long taskId,
        Long operatorId,
        String operatorName,
        String action,
        String fieldName,
        String oldValue,
        String newValue,
        String remark,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createTime
) {
}
