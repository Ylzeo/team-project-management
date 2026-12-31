package com.example.tpm.service.support;

import com.example.tpm.common.ResultCode;
import com.example.tpm.entity.Project;
import com.example.tpm.entity.ProjectMember;
import com.example.tpm.entity.Team;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.ProjectMapper;
import com.example.tpm.mapper.ProjectMemberMapper;
import com.example.tpm.mapper.TeamMapper;
import com.example.tpm.mapper.TeamMemberMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Component;

@Component
public class ProjectGuard {

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;

    public ProjectGuard(ProjectMapper projectMapper,
                        ProjectMemberMapper projectMemberMapper,
                        TeamMapper teamMapper,
                        TeamMemberMapper teamMemberMapper) {
        this.projectMapper = projectMapper;
        this.projectMemberMapper = projectMemberMapper;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
    }

    public Project requireProject(Long projectId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "项目不存在");
        }
        return project;
    }

    public void requireMember(Long projectId, Long userId) {
        Project project = requireProject(projectId);
        Team team = teamMapper.selectById(project.getTeamId());
        if (team == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "项目所属团队不存在");
        }

        if (userId.equals(team.getOwnerId())) {
            return;
        }

        Long teamMemberCount = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, team.getId())
                .eq(TeamMember::getUserId, userId));
        if (teamMemberCount == null || teamMemberCount == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "你不是该团队的成员");
        }

        Long count = projectMemberMapper.selectCount(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, userId));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "你不是该项目的成员");
        }
    }

    public boolean canManage(Project project, Long userId) {
        if (project.getOwnerId().equals(userId)) {
            return true;
        }
        Team team = teamMapper.selectById(project.getTeamId());
        return team != null && userId.equals(team.getOwnerId());
    }

    public void requireManage(Project project, Long userId) {
        if (!canManage(project, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有项目负责人可以执行该操作");
        }

        requireMember(project.getId(), userId);
    }
}
