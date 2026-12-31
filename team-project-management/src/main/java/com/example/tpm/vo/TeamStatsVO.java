package com.example.tpm.vo;

import java.math.BigDecimal;

public record TeamStatsVO(
        Long teamId,
        String teamName,
        Long memberCount,
        Long projectCount,
        Long taskTotal,
        Long doneCount,
        Long overdueCount,
        BigDecimal completionRate
) {
}
