package com.example.tpm.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordDTO(

        @NotBlank(message = "原密码不能为空")
        String oldPassword,

        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 20, message = "新密码长度需为 6～20 位")
        String newPassword,

        @NotBlank(message = "确认密码不能为空")
        String confirmPassword
) {
}
