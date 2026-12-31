package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeamCreateDTO(
        @NotBlank(message = "团队名称不能为空")
        @Size(max = 100, message = "团队名称不能超过 100 个字符")
        String teamName,

        @Size(max = 500, message = "团队简介不能超过 500 个字符")
        String description
) {
}
