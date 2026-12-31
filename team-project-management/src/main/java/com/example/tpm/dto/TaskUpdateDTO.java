package com.example.tpm.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record TaskUpdateDTO(
        @NotBlank(message = "任务标题不能为空")
        @Size(max = 100, message = "任务标题不能超过 100 个字符")
        String taskName,

        @Size(max = 2000, message = "任务描述不能超过 2000 个字符")
        String description,

        String priority,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime dueDate
) {
}
