package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProjectCreateDTO(
        @NotNull(message = "所属团队不能为空")
        Long teamId,

        @NotBlank(message = "项目名称不能为空")
        @Size(max = 100, message = "项目名称不能超过 100 个字符")
        String projectName,

        @Size(max = 1000, message = "项目简介不能超过 1000 个字符")
        String description,

        LocalDate startDate,

        LocalDate endDate
) {
}
