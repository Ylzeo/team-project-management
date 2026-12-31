package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TeamVO(
        Long id,
        String teamName,
        String description,
        Long ownerId,
        String ownerName,
        String inviteCode,
        Long memberCount,
        String myRole,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createTime
) {
}
