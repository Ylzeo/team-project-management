package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.service.StatsService;
import com.example.tpm.vo.WarningTaskVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/warnings")
public class WarningController {

    private final StatsService statsService;

    public WarningController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/project/{projectId}")
    public Result<List<WarningTaskVO>> projectWarnings(@PathVariable("projectId") Long projectId) {
        return Result.success(statsService.projectWarnings(projectId));
    }

    @GetMapping("/team/{teamId}")
    public Result<List<WarningTaskVO>> teamWarnings(@PathVariable("teamId") Long teamId) {
        return Result.success(statsService.teamWarnings(teamId));
    }

    @GetMapping("/my")
    public Result<List<WarningTaskVO>> myWarnings() {
        return Result.success(statsService.myWarnings());
    }
}
