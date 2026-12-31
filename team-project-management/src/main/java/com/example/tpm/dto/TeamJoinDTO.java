package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TeamJoinDTO(
        @NotBlank(message = "邀请码不能为空")
        @Size(max = 20, message = "邀请码长度不合法")
        String inviteCode
) {
}
