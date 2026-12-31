package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TaskVO(
        Long id,
        Long projectId,
        String projectName,
        String taskName,
        String description,
        String priority,
        String status,
        Long assigneeId,
        String assigneeName,
        Long creatorId,
        String creatorName,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime dueDate,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime completeTime,
        Boolean overdue,
        Boolean dueSoon,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createTime
) {
}
