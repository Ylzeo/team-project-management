package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TeamMemberVO(
        Long id,
        Long userId,
        String username,
        String realName,
        String memberRole,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime joinTime
) {
}
