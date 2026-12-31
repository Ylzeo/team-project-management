package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.entity.Team;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.StatsMapper;
import com.example.tpm.mapper.TeamMapper;
import com.example.tpm.mapper.TeamMemberMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.StatsService;
import com.example.tpm.service.SysConfigService;
import com.example.tpm.service.support.ProjectGuard;
import com.example.tpm.vo.MemberLoadVO;
import com.example.tpm.vo.ProjectStatsVO;
import com.example.tpm.vo.TeamStatsVO;
import com.example.tpm.vo.WarningTaskVO;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatsServiceImpl implements StatsService {

    private final StatsMapper statsMapper;
    private final ProjectGuard projectGuard;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final SysConfigService sysConfigService;

    public StatsServiceImpl(StatsMapper statsMapper,
                            ProjectGuard projectGuard,
                            TeamMapper teamMapper,
                            TeamMemberMapper teamMemberMapper,
                            SysConfigService sysConfigService) {
        this.statsMapper = statsMapper;
        this.projectGuard = projectGuard;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
        this.sysConfigService = sysConfigService;
    }

    @Override
    public ProjectStatsVO projectStats(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        ProjectStatsVO stats = statsMapper.selectProjectStats(projectId, warningThresholdHours());
        if (stats == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "项目不存在");
        }
        return stats;
    }

    @Override
    public List<MemberLoadVO> memberLoad(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        return statsMapper.selectMemberLoad(projectId);
    }

    @Override
    public TeamStatsVO teamStats(Long teamId) {
        Long userId = SecurityUtils.currentUserId();
        requireTeamMember(teamId, userId);
        TeamStatsVO stats = statsMapper.selectTeamStats(teamId);
        if (stats == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "团队不存在");
        }
        return stats;
    }

    @Override
    public List<WarningTaskVO> projectWarnings(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        return statsMapper.selectProjectWarnings(projectId, warningThresholdHours());
    }

    @Override
    public List<WarningTaskVO> teamWarnings(Long teamId) {
        Long userId = SecurityUtils.currentUserId();
        requireTeamMember(teamId, userId);
        return statsMapper.selectTeamWarnings(teamId, warningThresholdHours());
    }

    @Override
    public List<WarningTaskVO> myWarnings() {
        return statsMapper.selectMyWarnings(SecurityUtils.currentUserId(), warningThresholdHours());
    }

    private int warningThresholdHours() {
        return sysConfigService.getWarningThresholdHours();
    }

    private void requireTeamMember(Long teamId, Long userId) {
        Team team = teamMapper.selectById(teamId);
        if (team == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "团队不存在");
        }
        Long count = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "你不是该团队的成员");
        }
    }
}
