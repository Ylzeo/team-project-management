package com.example.tpm.vo;

import java.math.BigDecimal;

public record MemberLoadVO(
        Long userId,
        String realName,
        Long totalCount,
        Long todoCount,
        Long doingCount,
        Long doneCount,
        Long overdueCount,
        BigDecimal completionRate
) {
}
