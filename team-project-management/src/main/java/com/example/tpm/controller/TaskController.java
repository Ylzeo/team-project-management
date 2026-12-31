package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.dto.CommentCreateDTO;
import com.example.tpm.dto.TaskCreateDTO;
import com.example.tpm.dto.TaskUpdateDTO;
import com.example.tpm.service.TaskService;
import com.example.tpm.vo.TaskCommentVO;
import com.example.tpm.vo.TaskHistoryVO;
import com.example.tpm.vo.TaskVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    public Result<TaskVO> create(@Valid @RequestBody TaskCreateDTO dto) {
        return Result.success("任务创建成功", taskService.create(dto));
    }

    @GetMapping
    public Result<List<TaskVO>> list(@RequestParam("projectId") Long projectId,
                                     @RequestParam(value = "status", required = false) String status,
                                     @RequestParam(value = "assigneeId", required = false) Long assigneeId,
                                     @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(taskService.list(projectId, status, assigneeId, keyword));
    }

    @GetMapping("/my")
    public Result<List<TaskVO>> myTasks(@RequestParam(value = "status", required = false) String status) {
        return Result.success(taskService.myTasks(status));
    }

    @GetMapping("/board")
    public Result<Map<String, List<TaskVO>>> board(@RequestParam("projectId") Long projectId) {
        return Result.success(taskService.board(projectId));
    }

    @GetMapping("/{taskId}")
    public Result<TaskVO> detail(@PathVariable("taskId") Long taskId) {
        return Result.success(taskService.detail(taskId));
    }

    @PutMapping("/{taskId}")
    public Result<TaskVO> update(@PathVariable("taskId") Long taskId,
                                 @Valid @RequestBody TaskUpdateDTO dto) {
        return Result.success("任务修改成功", taskService.update(taskId, dto));
    }

    @PutMapping("/{taskId}/status")
    public Result<TaskVO> updateStatus(@PathVariable("taskId") Long taskId,
                                       @RequestParam("status") String status) {
        return Result.success("任务状态已更新", taskService.updateStatus(taskId, status));
    }

    @PutMapping("/{taskId}/assignee")
    public Result<TaskVO> assign(@PathVariable("taskId") Long taskId,
                                 @RequestParam(value = "assigneeId", required = false) Long assigneeId) {
        return Result.success("任务分派成功", taskService.assign(taskId, assigneeId));
    }

    @DeleteMapping("/{taskId}")
    public Result<Void> delete(@PathVariable("taskId") Long taskId) {
        taskService.delete(taskId);
        return Result.success("任务已删除", null);
    }

    @GetMapping("/{taskId}/history")
    public Result<List<TaskHistoryVO>> history(@PathVariable("taskId") Long taskId) {
        return Result.success(taskService.history(taskId));
    }

    @GetMapping("/{taskId}/comments")
    public Result<List<TaskCommentVO>> listComments(@PathVariable("taskId") Long taskId) {
        return Result.success(taskService.listComments(taskId));
    }

    @PostMapping("/{taskId}/comments")
    public Result<List<TaskCommentVO>> addComment(@PathVariable("taskId") Long taskId,
                                                  @Valid @RequestBody CommentCreateDTO dto) {
        return Result.success("评论成功", taskService.addComment(taskId, dto));
    }

    @DeleteMapping("/{taskId}/comments/{commentId}")
    public Result<List<TaskCommentVO>> deleteComment(@PathVariable("taskId") Long taskId,
                                                     @PathVariable("commentId") Long commentId) {
        return Result.success("评论已删除", taskService.deleteComment(taskId, commentId));
    }
}
