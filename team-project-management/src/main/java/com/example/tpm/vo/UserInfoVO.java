package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;
import java.util.List;

public record UserInfoVO(

        Long id,
        String username,
        String realName,
        String email,
        String phone,
        Integer status,
        List<String> roles,

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        LocalDateTime createTime
) {
}
