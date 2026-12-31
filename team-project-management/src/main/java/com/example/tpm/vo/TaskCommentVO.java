package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDateTime;

public record TaskCommentVO(
        Long id,
        Long taskId,
        Long userId,
        String username,
        String realName,
        String content,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createTime
) {
}
