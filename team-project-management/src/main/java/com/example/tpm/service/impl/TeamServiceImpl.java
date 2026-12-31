package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.dto.TeamCreateDTO;
import com.example.tpm.dto.TeamJoinDTO;
import com.example.tpm.dto.TeamUpdateDTO;
import com.example.tpm.entity.Project;
import com.example.tpm.entity.ProjectMember;
import com.example.tpm.entity.Task;
import com.example.tpm.entity.TaskHistory;
import com.example.tpm.entity.Team;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.entity.TaskComment;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.ProjectMapper;
import com.example.tpm.mapper.ProjectMemberMapper;
import com.example.tpm.mapper.TaskMapper;
import com.example.tpm.mapper.TaskCommentMapper;
import com.example.tpm.mapper.TaskHistoryMapper;
import com.example.tpm.mapper.TeamMapper;
import com.example.tpm.mapper.TeamMemberMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.TeamService;
import com.example.tpm.vo.TeamMemberVO;
import com.example.tpm.vo.TeamVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class TeamServiceImpl implements TeamService {

    private static final Logger log = LoggerFactory.getLogger(TeamServiceImpl.class);

    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_MEMBER = "MEMBER";

    private static final char[] CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int CODE_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TeamMapper teamMapper;
    private final TeamMemberMapper memberMapper;
    private final ProjectMapper projectMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final TaskMapper taskMapper;
    private final TaskHistoryMapper taskHistoryMapper;
    private final TaskCommentMapper taskCommentMapper;

    public TeamServiceImpl(TeamMapper teamMapper,
                           TeamMemberMapper memberMapper,
                           ProjectMapper projectMapper,
                           ProjectMemberMapper projectMemberMapper,
                           TaskMapper taskMapper,
                           TaskHistoryMapper taskHistoryMapper,
                           TaskCommentMapper taskCommentMapper) {
        this.teamMapper = teamMapper;
        this.memberMapper = memberMapper;
        this.projectMapper = projectMapper;
        this.projectMemberMapper = projectMemberMapper;
        this.taskMapper = taskMapper;
        this.taskHistoryMapper = taskHistoryMapper;
        this.taskCommentMapper = taskCommentMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeamVO create(TeamCreateDTO dto) {
        Long userId = SecurityUtils.currentUserId();

        Team team = new Team();
        team.setTeamName(dto.teamName().trim());
        team.setDescription(dto.description());
        team.setOwnerId(userId);
        team.setInviteCode(generateInviteCode());
        team.setStatus(1);
        teamMapper.insert(team);

        TeamMember owner = new TeamMember();
        owner.setTeamId(team.getId());
        owner.setUserId(userId);
        owner.setMemberRole(ROLE_OWNER);
        memberMapper.insert(owner);

        log.info("团队创建成功: teamId={}, ownerId={}, name={}", team.getId(), userId, team.getTeamName());
        return detail(team.getId());
    }

    @Override
    public List<TeamVO> myTeams() {
        return teamMapper.selectMyTeams(SecurityUtils.currentUserId());
    }

    @Override
    public TeamVO detail(Long teamId) {
        requireMember(teamId);
        TeamVO vo = teamMapper.selectTeamDetail(teamId, SecurityUtils.currentUserId());
        if (vo == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "团队不存在或已解散");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeamVO update(Long teamId, TeamUpdateDTO dto) {
        requireOwner(teamId);

        teamMapper.update(null, new LambdaUpdateWrapper<Team>()
                .eq(Team::getId, teamId)
                .set(Team::getTeamName, dto.teamName().trim())
                .set(Team::getDescription, dto.description()));

        log.info("团队信息修改成功: teamId={}", teamId);
        return detail(teamId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void dissolve(Long teamId) {
        requireOwner(teamId);

        List<Long> projectIds = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                        .eq(Project::getTeamId, teamId))
                .stream().map(Project::getId).toList();
        if (!projectIds.isEmpty()) {
            List<Long> taskIds = findProjectTaskIds(projectIds);
            if (!taskIds.isEmpty()) {
                taskCommentMapper.delete(new LambdaQueryWrapper<TaskComment>()
                        .in(TaskComment::getTaskId, taskIds));
                taskHistoryMapper.delete(new LambdaQueryWrapper<TaskHistory>()
                        .in(TaskHistory::getTaskId, taskIds));
                taskMapper.delete(new LambdaQueryWrapper<Task>()
                        .in(Task::getProjectId, projectIds));
            }
            projectMemberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
                    .in(ProjectMember::getProjectId, projectIds));
            projectMapper.delete(new LambdaQueryWrapper<Project>().eq(Project::getTeamId, teamId));
        }

        teamMapper.deleteById(teamId);
        memberMapper.delete(new LambdaQueryWrapper<TeamMember>().eq(TeamMember::getTeamId, teamId));
        log.info("团队已解散: teamId={}, 同时清理项目 {} 个", teamId, projectIds.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TeamVO joinByInviteCode(TeamJoinDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        String code = dto.inviteCode().trim().toUpperCase();

        Team team = teamMapper.selectOne(
                new LambdaQueryWrapper<Team>().eq(Team::getInviteCode, code));
        if (team == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "邀请码无效");
        }

        Long exists = memberMapper.selectCount(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, team.getId())
                .eq(TeamMember::getUserId, userId));
        if (exists != null && exists > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "你已经是该团队的成员");
        }

        TeamMember member = new TeamMember();
        member.setTeamId(team.getId());
        member.setUserId(userId);
        member.setMemberRole(ROLE_MEMBER);
        memberMapper.insert(member);

        log.info("用户加入团队: teamId={}, userId={}", team.getId(), userId);
        return detail(team.getId());
    }

    @Override
    public List<TeamMemberVO> members(Long teamId) {
        requireMember(teamId);
        return memberMapper.selectMembers(teamId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long teamId, Long userId) {
        TeamMember me = requireMember(teamId);
        Long currentUserId = SecurityUtils.currentUserId();

        if (currentUserId.equals(userId)) {

            if (ROLE_OWNER.equals(me.getMemberRole())) {
                throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                        "负责人不能退出团队，请先转让负责人或解散团队");
            }
            removeMemberRelations(teamId, currentUserId);
            log.info("成员退出团队: teamId={}, userId={}", teamId, currentUserId);
            return;
        }

        requireOwner(teamId);
        TeamMember target = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "该用户不是团队成员");
        }
        removeMemberRelations(teamId, userId);
        log.info("成员被移除: teamId={}, userId={}", teamId, userId);
    }

    private void removeMemberRelations(Long teamId, Long userId) {
        List<Long> projectIds = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                        .eq(Project::getTeamId, teamId))
                .stream()
                .map(Project::getId)
                .toList();

        if (!projectIds.isEmpty()) {
            List<Task> activeTasks = taskMapper.selectList(new LambdaQueryWrapper<Task>()
                    .in(Task::getProjectId, projectIds)
                    .eq(Task::getAssigneeId, userId)
                    .ne(Task::getStatus, Task.STATUS_DONE));
            if (!activeTasks.isEmpty()) {
                List<Long> taskIds = activeTasks.stream().map(Task::getId).toList();
                taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                        .in(Task::getId, taskIds)
                        .set(Task::getAssigneeId, null));
                for (Task task : activeTasks) {
                    TaskHistory history = new TaskHistory();
                    history.setTaskId(task.getId());
                    history.setOperatorId(SecurityUtils.currentUserId());
                    history.setAction(TaskHistory.ACTION_ASSIGN);
                    history.setFieldName("负责人");
                    history.setOldValue(String.valueOf(userId));
                    history.setNewValue(null);
                    history.setRemark("成员移出团队，系统自动取消分派");
                    taskHistoryMapper.insert(history);
                }
            }
            projectMemberMapper.delete(new LambdaQueryWrapper<ProjectMember>()
                    .in(ProjectMember::getProjectId, projectIds)
                    .eq(ProjectMember::getUserId, userId));
        }

        memberMapper.delete(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
    }

    private List<Long> findProjectTaskIds(List<Long> projectIds) {
        return taskMapper.selectList(new LambdaQueryWrapper<Task>()
                        .in(Task::getProjectId, projectIds))
                .stream().map(Task::getId).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferOwner(Long teamId, Long newOwnerId) {
        TeamMember me = requireOwner(teamId);
        if (me.getUserId().equals(newOwnerId)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "该用户已经是团队负责人");
        }

        TeamMember target = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, newOwnerId));
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "该用户不是团队成员，无法转让");
        }

        Team teamUpdate = new Team();
        teamUpdate.setId(teamId);
        teamUpdate.setOwnerId(newOwnerId);
        teamMapper.updateById(teamUpdate);

        TeamMember newOwner = new TeamMember();
        newOwner.setId(target.getId());
        newOwner.setMemberRole(ROLE_OWNER);
        memberMapper.updateById(newOwner);

        TeamMember oldOwner = new TeamMember();
        oldOwner.setId(me.getId());
        oldOwner.setMemberRole(ROLE_MEMBER);
        memberMapper.updateById(oldOwner);

        log.info("团队负责人转让: teamId={}, from={}, to={}", teamId, me.getUserId(), newOwnerId);
    }

    @Override
    public TeamMember requireMember(Long teamId) {
        Long userId = SecurityUtils.currentUserId();
        Team team = teamMapper.selectById(teamId);
        if (team == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "团队不存在或已解散");
        }
        TeamMember member = memberMapper.selectOne(new LambdaQueryWrapper<TeamMember>()
                .eq(TeamMember::getTeamId, teamId)
                .eq(TeamMember::getUserId, userId));
        if (member == null) {

            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "你不是该团队的成员");
        }
        return member;
    }

    private TeamMember requireOwner(Long teamId) {
        TeamMember me = requireMember(teamId);
        if (!ROLE_OWNER.equals(me.getMemberRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有团队负责人可以执行该操作");
        }
        return me;
    }

    private String generateInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder builder = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CODE_CHARS[RANDOM.nextInt(CODE_CHARS.length)]);
            }
            String code = builder.toString();
            Long exists = teamMapper.selectCount(
                    new LambdaQueryWrapper<Team>().eq(Team::getInviteCode, code));
            if (exists == null || exists == 0) {
                return code;
            }
            log.warn("邀请码冲突，重新生成: {}", code);
        }
        throw new BusinessException("邀请码生成失败，请稍后重试");
    }
}
