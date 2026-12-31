package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConfigUpdateDTO(
        @NotBlank(message = "配置键不能为空")
        @Size(max = 100, message = "配置键长度不合法")
        String configKey,

        @NotNull(message = "配置值不能为空")
        @Size(max = 500, message = "配置值长度不能超过 500 个字符")
        String configValue
) {
}
