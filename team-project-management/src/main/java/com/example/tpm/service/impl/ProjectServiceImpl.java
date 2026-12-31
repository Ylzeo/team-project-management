package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.dto.ProjectCreateDTO;
import com.example.tpm.dto.ProjectMemberAddDTO;
import com.example.tpm.dto.ProjectUpdateDTO;
import com.example.tpm.entity.Project;
import com.example.tpm.entity.ProjectMember;
import com.example.tpm.entity.Task;
import com.example.tpm.entity.TaskComment;
import com.example.tpm.entity.TaskHistory;
import com.example.tpm.entity.Team;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.ProjectMapper;
import com.example.tpm.mapper.ProjectMemberMapper;
import com.example.tpm.mapper.TaskMapper;
import com.example.tpm.mapper.TaskCommentMapper;
import com.example.tpm.mapper.TaskHistoryMapper;
import com.example.tpm.mapper.TeamMapper;
import com.example.tpm.mapper.TeamMemberMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.ProjectService;
import com.example.tpm.service.SysConfigService;
import com.example.tpm.service.support.ProjectGuard;
import com.example.tpm.vo.ProjectVO;
import com.example.tpm.vo.TeamMemberVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private static final String ROLE_MANAGER = "MANAGER";
    private static final String ROLE_MEMBER = "MEMBER";
    private static final Set<String> ALLOWED_STATUS =
            Set.of(Project.STATUS_PLANNING, Project.STATUS_IN_PROGRESS, Project.STATUS_FINISHED, Project.STATUS_ARCHIVED);

    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final TaskMapper taskMapper;
    private final TaskHistoryMapper taskHistoryMapper;
    private final TaskCommentMapper taskCommentMapper;
    private final ProjectGuard projectGuard;
    private final SysConfigService sysConfigService;

    public ProjectServiceImpl(ProjectMapper projectMapper,
                              ProjectMemberMapper projectMemberMapper,
                              TeamMapper teamMapper,
                              TeamMemberMapper teamMemberMapper,
                              TaskMapper taskMapper,
                              TaskHistoryMapper taskHistoryMapper,
                              TaskCommentMapper taskCommentMapper,
                              ProjectGuard projectGuard,
                              SysConfigService sysConfigService) {
        this.projectMapper = projectMapper;
        this.projectMemberMapper = projectMemberMapper;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
        this.taskMapper = taskMapper;
        this.taskHistoryMapper = taskHistoryMapper;
        this.taskCommentMapper = taskCommentMapper;
        this.projectGuard = projectGuard;
        this.sysConfigService = sysConfigService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProjectVO create(ProjectCreateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        Team team = requireTeam(dto.teamId());
        requireTeamMember(team.getId(), userId);
        checkDateRange(dto.startDate(), dto.endDate());

        Project project = new Project();
        project.setTeamId(team.getId());
        project.setProjectName(dto.projectName().trim());
        project.setDescription(dto.description());
        project.setStatus(Project.STATUS_PLANNING);
        project.setOwnerId(userId);
        project.setStartDate(dto.startDate());
        project.setEndDate(dto.endDate());
        projectMapper.insert(project);

        ProjectMember member = new ProjectMember();
        member.setProjectId(project.getId());
        member.setUserId(userId);
        member.setMemberRole(ROLE_MANAGER);
        projectMemberMapper.insert(member);

        return projectMapper.selectProjectDetail(project.getId(), userId, warningThresholdHours());
    }

    @Override
    public List<ProjectVO> list(Long teamId) {
        Long userId = SecurityUtils.currentUserId();
        if (teamId == null) {
            return projectMapper.selectByUser(userId, warningThresholdHours());
        }
        requireTeam(teamId);
        requireTeamMember(teamId, userId);
        return projectMapper.selectByTeam(teamId, userId, warningThresholdHours());
    }

    @Override
    public ProjectVO detail(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        return projectMapper.selectProjectDetail(project.getId(), userId, warningThresholdHours());
    }

    @Override
    public ProjectVO update(Long projectId, ProjectUpdateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireManage(project, userId);
        checkDateRange(dto.startDate(), dto.endDate());

        projectMapper.update(null, new LambdaUpdateWrapper<Project>()
                .eq(Project::getId, projectId)
                .set(Project::getProjectName, dto.projectName().trim())
                .set(Project::getDescription, dto.description())
                .set(Project::getStartDate, dto.startDate())
                .set(Project::getEndDate, dto.endDate()));
        return projectMapper.selectProjectDetail(projectId, userId, warningThresholdHours());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireManage(project, userId);

        List<Long> taskIds = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                        .select(Task::getId).eq(Task::getProjectId, projectId))
                .stream().map(Task::getId).toList();
        if (!taskIds.isEmpty()) {
            taskCommentMapper.delete(new LambdaQueryWrapper<TaskComment>()
                    .in(TaskComment::getTaskId, taskIds));
            taskHistoryMapper.delete(new LambdaQueryWrapper<TaskHistory>()
                    .in(TaskHistory::getTaskId, taskIds));
            taskMapper.delete(new LambdaQueryWrapper<Task>().eq(Task::getProjectId, projectId));
        }
        projectMapper.deleteById(projectId);
        projectMemberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId));
    }

    @Override
    public ProjectVO updateStatus(Long projectId, String status) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireManage(project, userId);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(normalized)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "项目状态只能是 PLANNING、IN_PROGRESS、FINISHED、ARCHIVED");
        }
        project.setStatus(normalized);
        projectMapper.updateById(project);
        return projectMapper.selectProjectDetail(projectId, userId, warningThresholdHours());
    }

    @Override
    public List<TeamMemberVO> listMembers(Long projectId) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        return projectMemberMapper.selectMembers(projectId);
    }

    @Override
    public List<TeamMemberVO> addMember(Long projectId, ProjectMemberAddDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireManage(project, userId);

        Long targetUserId = dto.userId();

        Long teamMemberCount = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, project.getTeamId())
                .eq(TeamMember::getUserId, targetUserId));
        if (teamMemberCount == null || teamMemberCount == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "该用户不是团队成员，请先将其加入团队");
        }

        Long exists = projectMemberMapper.selectCount(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, targetUserId));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "该用户已经是项目成员");
        }

        ProjectMember member = new ProjectMember();
        member.setProjectId(projectId);
        member.setUserId(targetUserId);
        member.setMemberRole(ROLE_MEMBER);
        projectMemberMapper.insert(member);
        return projectMemberMapper.selectMembers(projectId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<TeamMemberVO> removeMember(Long projectId, Long memberUserId) {
        Long userId = SecurityUtils.currentUserId();
        Project project = projectGuard.requireProject(projectId);
        projectGuard.requireManage(project, userId);

        if (project.getOwnerId().equals(memberUserId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "不能移除项目负责人，请先移交负责人或删除项目");
        }
        List<Task> activeTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                .eq(Task::getProjectId, projectId)
                .eq(Task::getAssigneeId, memberUserId)
                .eq(Task::getDeleted, 0)
                .ne(Task::getStatus, Task.STATUS_DONE));
        if (!activeTasks.isEmpty()) {
            List<Long> taskIds = activeTasks.stream().map(Task::getId).toList();
            taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                    .in(Task::getId, taskIds)
                    .set(Task::getAssigneeId, null));
            for (Task task : activeTasks) {
                TaskHistory history = new TaskHistory();
                history.setTaskId(task.getId());
                history.setOperatorId(userId);
                history.setAction(TaskHistory.ACTION_ASSIGN);
                history.setFieldName("负责人");
                history.setOldValue(String.valueOf(memberUserId));
                history.setNewValue(null);
                history.setRemark("成员移出项目，系统自动取消分派");
                taskHistoryMapper.insert(history);
            }
        }

        int removed = projectMemberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, memberUserId));
        if (removed == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "该用户不在项目成员中");
        }
        return projectMemberMapper.selectMembers(projectId);
    }

    private Team requireTeam(Long teamId) {
        Team team = teamMapper.selectById(teamId);
        if (team == null || Integer.valueOf(1).equals(team.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "团队不存在");
        }
        return team;
    }

    private void requireTeamMember(Long teamId, Long userId) {
        Long count = teamMemberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "你不是该团队的成员");
        }
    }

    private void checkDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "结束日期不能早于开始日期");
        }
    }

    private int warningThresholdHours() {
        return sysConfigService.getWarningThresholdHours();
    }
}
