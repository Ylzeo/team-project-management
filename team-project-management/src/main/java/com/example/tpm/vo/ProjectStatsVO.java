package com.example.tpm.vo;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProjectStatsVO(
        Long projectId,
        String projectName,
        String status,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
        Integer daysLeft,
        Long memberCount,
        Long taskTotal,
        Long todoCount,
        Long doingCount,
        Long doneCount,
        Long overdueCount,
        Long dueSoonCount,
        BigDecimal completionRate
) {
}
