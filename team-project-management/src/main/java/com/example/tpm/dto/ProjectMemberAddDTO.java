package com.example.tpm.dto;

import jakarta.validation.constraints.NotNull;

public record ProjectMemberAddDTO(
        @NotNull(message = "用户 ID 不能为空")
        Long userId
) {
}
