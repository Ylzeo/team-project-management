package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record WarningTaskVO(
        Long taskId,
        String taskName,
        Long projectId,
        String projectName,
        String assigneeName,
        String status,
        String priority,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime dueDate,
        String warningType,
        Integer remainHours
) {
}
