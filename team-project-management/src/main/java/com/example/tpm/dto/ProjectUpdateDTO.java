package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProjectUpdateDTO(
        @NotBlank(message = "项目名称不能为空")
        @Size(max = 100, message = "项目名称不能超过 100 个字符")
        String projectName,

        @Size(max = 1000, message = "项目简介不能超过 1000 个字符")
        String description,

        LocalDate startDate,

        LocalDate endDate
) {
}
