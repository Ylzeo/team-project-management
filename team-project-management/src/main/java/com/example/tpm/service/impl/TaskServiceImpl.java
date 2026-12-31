package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.dto.CommentCreateDTO;
import com.example.tpm.dto.TaskCreateDTO;
import com.example.tpm.dto.TaskUpdateDTO;
import com.example.tpm.entity.Project;
import com.example.tpm.entity.ProjectMember;
import com.example.tpm.entity.Task;
import com.example.tpm.entity.TaskComment;
import com.example.tpm.entity.TaskHistory;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.ProjectMemberMapper;
import com.example.tpm.mapper.TaskCommentMapper;
import com.example.tpm.mapper.TaskHistoryMapper;
import com.example.tpm.mapper.TaskMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.SysConfigService;
import com.example.tpm.service.TaskService;
import com.example.tpm.service.support.ProjectGuard;
import com.example.tpm.vo.TaskCommentVO;
import com.example.tpm.vo.TaskHistoryVO;
import com.example.tpm.vo.TaskVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class TaskServiceImpl implements TaskService {

    private static final Set<String> ALLOWED_STATUS =
            Set.of(Task.STATUS_TODO, Task.STATUS_DOING, Task.STATUS_DONE);
    private static final Set<String> ALLOWED_PRIORITY =
            Set.of(Task.PRIORITY_HIGH, Task.PRIORITY_MEDIUM, Task.PRIORITY_LOW);

    private final TaskMapper taskMapper;
    private final TaskHistoryMapper taskHistoryMapper;
    private final TaskCommentMapper taskCommentMapper;
    private final ProjectMemberMapper projectMemberMapper;
    private final ProjectGuard projectGuard;

    private final SysConfigService sysConfigService;

    public TaskServiceImpl(TaskMapper taskMapper,
                           TaskHistoryMapper taskHistoryMapper,
                           TaskCommentMapper taskCommentMapper,
                           ProjectMemberMapper projectMemberMapper,
                           ProjectGuard projectGuard,
                           SysConfigService sysConfigService) {
        this.taskMapper = taskMapper;
        this.taskHistoryMapper = taskHistoryMapper;
        this.taskCommentMapper = taskCommentMapper;
        this.projectMemberMapper = projectMemberMapper;
        this.projectGuard = projectGuard;
        this.sysConfigService = sysConfigService;
    }

    private int thresholdHours() {
        return sysConfigService.getWarningThresholdHours();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskVO create(TaskCreateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(dto.projectId());
        projectGuard.requireMember(dto.projectId(), userId);
        if (dto.assigneeId() != null) {
            checkAssigneeInProject(dto.projectId(), dto.assigneeId());
        }

        Task task = new Task();
        task.setProjectId(dto.projectId());
        task.setTaskName(dto.taskName().trim());
        task.setDescription(dto.description());
        task.setPriority(normalizePriority(dto.priority()));
        task.setStatus(Task.STATUS_TODO);
        task.setAssigneeId(dto.assigneeId());
        task.setCreatorId(userId);
        task.setDueDate(dto.dueDate());
        taskMapper.insert(task);

        record(task.getId(), TaskHistory.ACTION_CREATE, null, null, null,
                "创建任务：" + task.getTaskName());
        return taskMapper.selectTaskDetail(task.getId(), thresholdHours());
    }

    @Override
    public List<TaskVO> list(Long projectId, String status, Long assigneeId, String keyword) {
        Long userId = SecurityUtils.currentUserId();
        projectGuard.requireProject(projectId);
        projectGuard.requireMember(projectId, userId);
        return taskMapper.selectTaskList(projectId, normalizeStatus(status), assigneeId, keyword, thresholdHours());
    }

    @Override
    public List<TaskVO> myTasks(String status) {
        return taskMapper.selectMyTasks(SecurityUtils.currentUserId(), normalizeStatus(status), thresholdHours());
    }

    @Override
    public TaskVO detail(Long taskId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        return taskMapper.selectTaskDetail(taskId, thresholdHours());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskVO update(Long taskId, TaskUpdateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        requireEditPermission(task, userId);

        String taskName = dto.taskName().trim();
        String priority = normalizePriority(dto.priority());
        if (!Objects.equals(taskName, task.getTaskName())) {
            record(taskId, TaskHistory.ACTION_UPDATE, "任务标题", task.getTaskName(), taskName, null);
        }
        if (!Objects.equals(dto.description(), task.getDescription())) {
            record(taskId, TaskHistory.ACTION_UPDATE, "任务描述", task.getDescription(), dto.description(), null);
        }
        if (!Objects.equals(priority, task.getPriority())) {
            record(taskId, TaskHistory.ACTION_UPDATE, "优先级", task.getPriority(), priority, null);
        }
        if (!Objects.equals(dto.dueDate(), task.getDueDate())) {
            record(taskId, TaskHistory.ACTION_UPDATE, "截止时间",
                    String.valueOf(task.getDueDate()), String.valueOf(dto.dueDate()), null);
        }

        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getId, taskId)
                .set(Task::getTaskName, taskName)
                .set(Task::getDescription, dto.description())
                .set(Task::getPriority, priority)
                .set(Task::getDueDate, dto.dueDate()));
        return taskMapper.selectTaskDetail(taskId, thresholdHours());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskVO updateStatus(Long taskId, String status) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        Project project = projectGuard.requireProject(task.getProjectId());
        boolean allowed = userId.equals(task.getAssigneeId())
                || userId.equals(task.getCreatorId())
                || projectGuard.canManage(project, userId);
        if (!allowed) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有任务负责人、创建者或项目负责人可以推进任务状态");
        }

        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(normalized)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "任务状态只能是 TODO、DOING、DONE");
        }
        if (normalized.equals(task.getStatus())) {
            return taskMapper.selectTaskDetail(taskId, thresholdHours());
        }

        LocalDateTime completeTime = Task.STATUS_DONE.equals(normalized) ? LocalDateTime.now() : null;
        String oldStatus = task.getStatus();

        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getId, taskId)
                .set(Task::getStatus, normalized)
                .set(Task::getCompleteTime, completeTime));
        record(taskId, TaskHistory.ACTION_STATUS, "任务状态", oldStatus, normalized, null);
        return taskMapper.selectTaskDetail(taskId, thresholdHours());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TaskVO assign(Long taskId, Long assigneeId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        Project project = projectGuard.requireProject(task.getProjectId());
        if (!projectGuard.canManage(project, userId) && !userId.equals(task.getCreatorId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有项目负责人或任务创建者可以分派任务");
        }
        if (assigneeId != null) {
            checkAssigneeInProject(task.getProjectId(), assigneeId);
        }
        record(taskId, TaskHistory.ACTION_ASSIGN, "负责人",
                String.valueOf(task.getAssigneeId()), String.valueOf(assigneeId), null);

        taskMapper.update(null, new LambdaUpdateWrapper<Task>()
                .eq(Task::getId, taskId)
                .set(Task::getAssigneeId, assigneeId));
        return taskMapper.selectTaskDetail(taskId, thresholdHours());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long taskId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        Project project = projectGuard.requireProject(task.getProjectId());
        if (!projectGuard.canManage(project, userId) && !userId.equals(task.getCreatorId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有项目负责人或任务创建者可以删除任务");
        }
        record(taskId, TaskHistory.ACTION_DELETE, null, null, null, "删除任务：" + task.getTaskName());
        taskMapper.deleteById(taskId);
    }

    @Override
    public Map<String, List<TaskVO>> board(Long projectId) {
        List<TaskVO> all = list(projectId, null, null, null);
        Map<String, List<TaskVO>> result = new LinkedHashMap<>();
        result.put(Task.STATUS_TODO, new ArrayList<>());
        result.put(Task.STATUS_DOING, new ArrayList<>());
        result.put(Task.STATUS_DONE, new ArrayList<>());
        for (TaskVO vo : all) {
            result.computeIfAbsent(vo.status(), k -> new ArrayList<>()).add(vo);
        }
        return result;
    }

    @Override
    public List<TaskHistoryVO> history(Long taskId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        return taskHistoryMapper.selectHistory(taskId);
    }

    @Override
    public List<TaskCommentVO> listComments(Long taskId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);
        return taskCommentMapper.selectComments(taskId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<TaskCommentVO> addComment(Long taskId, CommentCreateDTO dto) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);

        TaskComment comment = new TaskComment();
        comment.setTaskId(taskId);
        comment.setUserId(userId);
        comment.setContent(dto.content().trim());
        taskCommentMapper.insert(comment);

        String summary = comment.getContent().length() > 100
                ? comment.getContent().substring(0, 100) + "..."
                : comment.getContent();
        record(taskId, TaskHistory.ACTION_COMMENT, null, null, null, summary);
        return taskCommentMapper.selectComments(taskId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<TaskCommentVO> deleteComment(Long taskId, Long commentId) {
        Long userId = SecurityUtils.currentUserId();
        Task task = requireTask(taskId);
        projectGuard.requireMember(task.getProjectId(), userId);

        TaskComment comment = taskCommentMapper.selectById(commentId);
        if (comment == null || !taskId.equals(comment.getTaskId())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "评论不存在");
        }
        Project project = projectGuard.requireProject(task.getProjectId());
        if (!userId.equals(comment.getUserId()) && !projectGuard.canManage(project, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只能删除自己发表的评论");
        }
        taskCommentMapper.deleteById(commentId);
        return taskCommentMapper.selectComments(taskId);
    }

    private Task requireTask(Long taskId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "任务不存在");
        }
        return task;
    }

    private void requireEditPermission(Task task, Long userId) {
        Project project = projectGuard.requireProject(task.getProjectId());
        boolean allowed = projectGuard.canManage(project, userId)
                || userId.equals(task.getCreatorId())
                || userId.equals(task.getAssigneeId());
        if (!allowed) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "只有任务负责人、创建者或项目负责人可以修改任务");
        }
    }

    private void checkAssigneeInProject(Long projectId, Long assigneeId) {
        Long count = projectMemberMapper.selectCount(new LambdaQueryWrapper<ProjectMember>()
                .eq(ProjectMember::getProjectId, projectId)
                .eq(ProjectMember::getUserId, assigneeId));
        if (count == null || count == 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "任务负责人必须是项目成员");
        }
    }

    private String normalizePriority(String priority) {
        if (priority == null || priority.isBlank()) {
            return Task.PRIORITY_MEDIUM;
        }
        String normalized = priority.trim().toUpperCase();
        if (!ALLOWED_PRIORITY.contains(normalized)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "优先级只能是 HIGH、MEDIUM、LOW");
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(normalized)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "任务状态只能是 TODO、DOING、DONE");
        }
        return normalized;
    }

    private void record(Long taskId, String action, String fieldName,
                        String oldValue, String newValue, String remark) {
        TaskHistory history = new TaskHistory();
        history.setTaskId(taskId);
        history.setOperatorId(SecurityUtils.currentUserId());
        history.setAction(action);
        history.setFieldName(fieldName);
        history.setOldValue(truncate(oldValue));
        history.setNewValue(truncate(newValue));
        history.setRemark(truncate(remark));
        taskHistoryMapper.insert(history);
    }

    private String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() > 500 ? value.substring(0, 500) : value;
    }
}
