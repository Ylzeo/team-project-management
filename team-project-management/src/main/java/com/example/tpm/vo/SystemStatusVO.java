package com.example.tpm.vo;

public record SystemStatusVO(String appName,
                             String version,
                             String startTime,
                             String uptime,
                             String javaVersion,
                             String osName,
                             int processors,
                             long heapUsedMb,
                             long heapMaxMb,
                             String dbProduct,
                             String dbVersion,
                             boolean dbConnected,
                             Counts counts,
                             Recent recent) {

    public record Counts(long users, long admins, long teams, long projects, long tasks, long comments) {
    }

    public record Recent(long users, long teams, long projects, long tasks) {
    }
}
