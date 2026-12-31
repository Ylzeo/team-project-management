package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.service.StatsService;
import com.example.tpm.vo.MemberLoadVO;
import com.example.tpm.vo.ProjectStatsVO;
import com.example.tpm.vo.TeamStatsVO;
import com.example.tpm.vo.WarningTaskVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/project/{projectId}")
    public Result<ProjectStatsVO> projectStats(@PathVariable("projectId") Long projectId) {
        return Result.success(statsService.projectStats(projectId));
    }

    @GetMapping("/project/{projectId}/members")
    public Result<List<MemberLoadVO>> memberLoad(@PathVariable("projectId") Long projectId) {
        return Result.success(statsService.memberLoad(projectId));
    }

    @GetMapping("/team/{teamId}")
    public Result<TeamStatsVO> teamStats(@PathVariable("teamId") Long teamId) {
        return Result.success(statsService.teamStats(teamId));
    }
}
