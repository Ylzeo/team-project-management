package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProjectVO(
        Long id,
        Long teamId,
        String teamName,
        String projectName,
        String description,
        String status,
        Long ownerId,
        String ownerName,
        Long memberCount,
        String myRole,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
        Long warningTaskCount,
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime createTime
) {
}
