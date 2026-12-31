package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.dto.TaskUpdateDTO;
import com.example.tpm.entity.Project;
import com.example.tpm.entity.ProjectMember;
import com.example.tpm.entity.SysUser;
import com.example.tpm.entity.Task;
import com.example.tpm.entity.TaskComment;
import com.example.tpm.entity.TaskHistory;
import com.example.tpm.entity.Team;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.ProjectMapper;
import com.example.tpm.mapper.ProjectMemberMapper;
import com.example.tpm.mapper.TaskCommentMapper;
import com.example.tpm.mapper.TaskHistoryMapper;
import com.example.tpm.mapper.TaskMapper;
import com.example.tpm.mapper.TeamMapper;
import com.example.tpm.mapper.TeamMemberMapper;
import com.example.tpm.security.LoginUser;
import com.example.tpm.service.support.ProjectGuard;
import com.example.tpm.service.SysConfigService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProjectPermissionRegressionTest {

    @BeforeAll
    static void initializeMybatisMetadata() {
        MybatisConfiguration configuration = new MybatisConfiguration();
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(configuration, "");
        TableInfoHelper.initTableInfo(assistant, Task.class);
        TableInfoHelper.initTableInfo(assistant, TaskComment.class);
        TableInfoHelper.initTableInfo(assistant, TaskHistory.class);
        TableInfoHelper.initTableInfo(assistant, Project.class);
        TableInfoHelper.initTableInfo(assistant, ProjectMember.class);
        TableInfoHelper.initTableInfo(assistant, Team.class);
        TableInfoHelper.initTableInfo(assistant, TeamMember.class);
    }

    @BeforeEach
    void authenticateAsMember() {
        authenticate(7L, "member");
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void removedProjectMemberCannotAdvanceTaskCreatedByThemselves() {
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);

        Task task = task(20L, 10L, 7L, 9L);
        Project project = project(10L, 3L, 2L);
        Team team = team(3L, 2L);
        taskMapper.on("selectById", args -> task);
        projectMapper.on("selectById", args -> project);
        teamMapper.on("selectById", args -> team);
        teamMemberMapper.on("selectCount", args -> 0L);

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        TaskServiceImpl service = new TaskServiceImpl(
                taskMapper.proxy, Stub.of(TaskHistoryMapper.class).proxy, Stub.of(TaskCommentMapper.class).proxy,
                projectMemberMapper.proxy, guard, Stub.<SysConfigService>of(SysConfigService.class).proxy);

        assertThatThrownBy(() -> service.updateStatus(20L, Task.STATUS_DOING))
                .isInstanceOf(BusinessException.class)
                .hasMessage("你不是该团队的成员");
        assertThat(taskMapper.count("update")).isZero();
    }

    @Test
    void taskPutUpdateCanClearOptionalFields() {
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);

        Task task = task(20L, 10L, 7L, 7L);
        task.setDescription("旧描述");
        Project project = project(10L, 3L, 7L);
        Team team = team(3L, 2L);
        taskMapper.on("selectById", args -> task);
        taskMapper.on("update", args -> 1);
        projectMapper.on("selectById", args -> project);
        teamMapper.on("selectById", args -> team);
        teamMemberMapper.on("selectCount", args -> 1L);
        projectMemberMapper.on("selectCount", args -> 1L);

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        TaskServiceImpl service = new TaskServiceImpl(
                taskMapper.proxy, Stub.of(TaskHistoryMapper.class).proxy, Stub.of(TaskCommentMapper.class).proxy,
                projectMemberMapper.proxy, guard, Stub.<SysConfigService>of(SysConfigService.class).proxy);

        service.update(20L, new TaskUpdateDTO("任务标题", null, "MEDIUM", null));

        @SuppressWarnings("unchecked")
        Wrapper<Task> updateWrapper = (Wrapper<Task>) taskMapper.last("update").args()[1];
        assertThat(updateWrapper.getSqlSet()).contains("description", "due_date");
    }

    @Test
    void taskAssigneeCanEditFieldsButCannotReassignOrDeleteOthersTask() {
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);

        Task task = task(20L, 10L, 9L, 7L);
        Project project = project(10L, 3L, 2L);
        Team team = team(3L, 2L);
        taskMapper.on("selectById", args -> task);
        taskMapper.on("update", args -> 1);
        projectMapper.on("selectById", args -> project);
        teamMapper.on("selectById", args -> team);
        teamMemberMapper.on("selectCount", args -> 1L);
        projectMemberMapper.on("selectCount", args -> 1L);

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        TaskServiceImpl service = new TaskServiceImpl(
                taskMapper.proxy, Stub.of(TaskHistoryMapper.class).proxy, Stub.of(TaskCommentMapper.class).proxy,
                projectMemberMapper.proxy, guard, Stub.<SysConfigService>of(SysConfigService.class).proxy);

        service.update(20L, new TaskUpdateDTO("负责人修改的标题", "新的描述", "HIGH", null));
        assertThat(taskMapper.count("update")).isEqualTo(1);

        assertThatThrownBy(() -> service.assign(20L, 8L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有项目负责人或任务创建者可以分派任务");
        assertThatThrownBy(() -> service.delete(20L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有项目负责人或任务创建者可以删除任务");
        assertThat(taskMapper.count("update")).isEqualTo(1);
        assertThat(taskMapper.count("deleteById")).isZero();
    }

    @Test
    void ordinaryProjectMemberCannotEditSomeoneElsesTask() {
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);

        Task task = task(20L, 10L, 9L, 8L);
        Project project = project(10L, 3L, 2L);
        Team team = team(3L, 2L);
        taskMapper.on("selectById", args -> task);
        projectMapper.on("selectById", args -> project);
        teamMapper.on("selectById", args -> team);
        teamMemberMapper.on("selectCount", args -> 1L);
        projectMemberMapper.on("selectCount", args -> 1L);

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        TaskServiceImpl service = new TaskServiceImpl(
                taskMapper.proxy, Stub.of(TaskHistoryMapper.class).proxy, Stub.of(TaskCommentMapper.class).proxy,
                projectMemberMapper.proxy, guard, Stub.<SysConfigService>of(SysConfigService.class).proxy);

        assertThatThrownBy(() -> service.update(20L, new TaskUpdateDTO("越权修改", null, "LOW", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("只有任务负责人、创建者或项目负责人可以修改任务");
        assertThat(taskMapper.count("update")).isZero();
    }

    @Test
    void projectGuardTreatsTeamOwnerAsProjectMember() {
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);
        projectMapper.on("selectById", args -> project(10L, 3L, 2L));
        teamMapper.on("selectById", args -> team(3L, 7L));

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        guard.requireMember(10L, 7L);

        assertThat(teamMemberMapper.count("selectCount")).isZero();
        assertThat(projectMemberMapper.count("selectCount")).isZero();
    }

    @Test
    void removingTeamMemberAlsoRemovesProjectMembershipAndActiveAssignments() {
        authenticate(1L, "owner");

        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<TaskHistoryMapper> taskHistoryMapper = Stub.of(TaskHistoryMapper.class);

        TeamMember owner = teamMember(11L, 3L, 1L, "OWNER");
        TeamMember target = teamMember(12L, 3L, 2L, "MEMBER");
        AtomicInteger selectOneCall = new AtomicInteger();
        teamMapper.on("selectById", args -> team(3L, 1L));
        teamMemberMapper.on("selectOne", args -> switch (selectOneCall.getAndIncrement()) {
            case 0, 1 -> owner;
            default -> target;
        });
        projectMapper.on("selectList", args -> List.of(project(10L, 3L, 1L)));
        taskMapper.on("selectList", args -> List.of(task(20L, 10L, 1L, 2L)));
        taskMapper.on("update", args -> 1);
        projectMemberMapper.on("delete", args -> 1);
        teamMemberMapper.on("delete", args -> 1);
        taskHistoryMapper.on("insert", args -> 1);

        TeamServiceImpl service = new TeamServiceImpl(
                teamMapper.proxy, teamMemberMapper.proxy, projectMapper.proxy,
                projectMemberMapper.proxy, taskMapper.proxy, taskHistoryMapper.proxy,
                Stub.of(TaskCommentMapper.class).proxy);
        service.removeMember(3L, 2L);

        assertThat(taskMapper.count("update")).isEqualTo(1);
        TaskHistory history = (TaskHistory) taskHistoryMapper.last("insert").args()[0];
        assertThat(history.getTaskId()).isEqualTo(20L);
        assertThat(history.getRemark()).contains("自动取消分派");
        assertThat(projectMemberMapper.count("delete")).isEqualTo(1);
        assertThat(teamMemberMapper.count("delete")).isEqualTo(1);
    }

    @Test
    void deletingProjectWithTaskDataCleansChildrenBeforeLogicalParents() {
        authenticate(1L, "owner");

        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);
        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<TaskHistoryMapper> taskHistoryMapper = Stub.of(TaskHistoryMapper.class);
        Stub<TaskCommentMapper> taskCommentMapper = Stub.of(TaskCommentMapper.class);
        List<String> cleanupOrder = new ArrayList<>();

        projectMapper.on("selectById", args -> project(10L, 3L, 1L));
        teamMapper.on("selectById", args -> team(3L, 1L));
        taskMapper.on("selectList", args -> List.of(task(20L, 10L, 1L, 2L), task(21L, 10L, 2L, null)));
        taskCommentMapper.on("delete", args -> {
            cleanupOrder.add("task_comment.delete");
            return 2;
        });
        taskHistoryMapper.on("delete", args -> {
            cleanupOrder.add("task_history.delete");
            return 3;
        });
        taskMapper.on("delete", args -> {
            cleanupOrder.add("task.delete");
            return 2;
        });
        projectMapper.on("deleteById", args -> {
            cleanupOrder.add("project.deleteById");
            return 1;
        });
        projectMemberMapper.on("delete", args -> {
            cleanupOrder.add("project_member.delete");
            return 1;
        });

        ProjectGuard guard = new ProjectGuard(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy);
        ProjectServiceImpl service = new ProjectServiceImpl(
                projectMapper.proxy, projectMemberMapper.proxy, teamMapper.proxy, teamMemberMapper.proxy,
                taskMapper.proxy, taskHistoryMapper.proxy, taskCommentMapper.proxy,
                guard, Stub.<SysConfigService>of(SysConfigService.class).proxy);

        service.delete(10L);

        assertThat(cleanupOrder).containsExactly(
                "task_comment.delete", "task_history.delete", "task.delete",
                "project.deleteById", "project_member.delete");
    }

    @Test
    void dissolvingTeamCleansEveryProjectChildBeforeProjectAndTeam() {
        authenticate(1L, "owner");

        Stub<TeamMapper> teamMapper = Stub.of(TeamMapper.class);
        Stub<TeamMemberMapper> teamMemberMapper = Stub.of(TeamMemberMapper.class);
        Stub<ProjectMapper> projectMapper = Stub.of(ProjectMapper.class);
        Stub<ProjectMemberMapper> projectMemberMapper = Stub.of(ProjectMemberMapper.class);
        Stub<TaskMapper> taskMapper = Stub.of(TaskMapper.class);
        Stub<TaskHistoryMapper> taskHistoryMapper = Stub.of(TaskHistoryMapper.class);
        Stub<TaskCommentMapper> taskCommentMapper = Stub.of(TaskCommentMapper.class);
        List<String> cleanupOrder = new ArrayList<>();

        teamMapper.on("selectById", args -> team(3L, 1L));
        teamMemberMapper.on("selectOne", args -> teamMember(11L, 3L, 1L, "OWNER"));
        projectMapper.on("selectList", args -> List.of(project(10L, 3L, 1L), project(11L, 3L, 1L)));
        taskMapper.on("selectList", args -> List.of(task(20L, 10L, 1L, 2L), task(21L, 11L, 2L, null)));
        taskCommentMapper.on("delete", args -> {
            cleanupOrder.add("task_comment.delete");
            return 2;
        });
        taskHistoryMapper.on("delete", args -> {
            cleanupOrder.add("task_history.delete");
            return 3;
        });
        taskMapper.on("delete", args -> {
            cleanupOrder.add("task.delete");
            return 2;
        });
        projectMemberMapper.on("delete", args -> {
            cleanupOrder.add("project_member.delete");
            return 2;
        });
        projectMapper.on("delete", args -> {
            cleanupOrder.add("project.delete");
            return 2;
        });
        teamMapper.on("deleteById", args -> {
            cleanupOrder.add("team.deleteById");
            return 1;
        });
        teamMemberMapper.on("delete", args -> {
            cleanupOrder.add("team_member.delete");
            return 2;
        });

        TeamServiceImpl service = new TeamServiceImpl(
                teamMapper.proxy, teamMemberMapper.proxy, projectMapper.proxy,
                projectMemberMapper.proxy, taskMapper.proxy, taskHistoryMapper.proxy,
                taskCommentMapper.proxy);

        service.dissolve(3L);

        assertThat(cleanupOrder).containsExactly(
                "task_comment.delete", "task_history.delete", "task.delete",
                "project_member.delete", "project.delete",
                "team.deleteById", "team_member.delete");
    }

    private static void authenticate(Long userId, String username) {
        SysUser user = new SysUser();
        user.setId(userId);
        user.setUsername(username);
        user.setPassword("encoded");
        user.setStatus(1);
        user.setDeleted(0);
        LoginUser loginUser = new LoginUser(user, List.of("MEMBER"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities()));
    }

    private static Task task(Long id, Long projectId, Long creatorId, Long assigneeId) {
        Task task = new Task();
        task.setId(id);
        task.setProjectId(projectId);
        task.setTaskName("任务");
        task.setPriority(Task.PRIORITY_MEDIUM);
        task.setStatus(Task.STATUS_TODO);
        task.setCreatorId(creatorId);
        task.setAssigneeId(assigneeId);
        return task;
    }

    private static Project project(Long id, Long teamId, Long ownerId) {
        Project project = new Project();
        project.setId(id);
        project.setTeamId(teamId);
        project.setOwnerId(ownerId);
        project.setProjectName("项目");
        return project;
    }

    private static Team team(Long id, Long ownerId) {
        Team team = new Team();
        team.setId(id);
        team.setOwnerId(ownerId);
        team.setTeamName("团队");
        return team;
    }

    private static TeamMember teamMember(Long id, Long teamId, Long userId, String role) {
        TeamMember member = new TeamMember();
        member.setId(id);
        member.setTeamId(teamId);
        member.setUserId(userId);
        member.setMemberRole(role);
        return member;
    }

    private record Invocation(String method, Object[] args) {
    }

    private static final class Stub<T> {

        private final T proxy;
        private final Map<String, Handler> handlers = new HashMap<>();
        private final List<Invocation> invocations = new ArrayList<>();

        @SuppressWarnings("unchecked")
        private Stub(Class<T> type) {
            proxy = (T) Proxy.newProxyInstance(
                    type.getClassLoader(),
                    new Class<?>[]{type},
                    (ignored, method, args) -> invoke(method, args == null ? new Object[0] : args));
        }

        static <T> Stub<T> of(Class<T> type) {
            return new Stub<>(type);
        }

        void on(String method, Handler handler) {
            handlers.put(method, handler);
        }

        long count(String method) {
            return invocations.stream().filter(item -> item.method().equals(method)).count();
        }

        Invocation last(String method) {
            return invocations.stream()
                    .filter(item -> item.method().equals(method))
                    .reduce((first, second) -> second)
                    .orElseThrow();
        }

        private Object invoke(Method method, Object[] args) throws Throwable {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "toString" -> "Stub(" + method.getDeclaringClass().getSimpleName() + ")";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            }
            invocations.add(new Invocation(method.getName(), args));
            Handler handler = handlers.get(method.getName());
            return handler == null ? defaultValue(method.getReturnType()) : handler.invoke(args);
        }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) {
                return null;
            }
            if (type == boolean.class) {
                return false;
            }
            if (type == long.class) {
                return 0L;
            }
            if (type == double.class) {
                return 0D;
            }
            if (type == float.class) {
                return 0F;
            }
            if (type == short.class) {
                return (short) 0;
            }
            if (type == byte.class) {
                return (byte) 0;
            }
            if (type == char.class) {
                return (char) 0;
            }
            return 0;
        }
    }

    @FunctionalInterface
    private interface Handler {
        Object invoke(Object[] args) throws Throwable;
    }
}
