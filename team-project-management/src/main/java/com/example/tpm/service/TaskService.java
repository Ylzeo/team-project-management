package com.example.tpm.service;

import com.example.tpm.dto.CommentCreateDTO;
import com.example.tpm.dto.TaskCreateDTO;
import com.example.tpm.dto.TaskUpdateDTO;
import com.example.tpm.vo.TaskCommentVO;
import com.example.tpm.vo.TaskHistoryVO;
import com.example.tpm.vo.TaskVO;

import java.util.List;
import java.util.Map;

public interface TaskService {

    TaskVO create(TaskCreateDTO dto);

    List<TaskVO> list(Long projectId, String status, Long assigneeId, String keyword);

    List<TaskVO> myTasks(String status);

    TaskVO detail(Long taskId);

    TaskVO update(Long taskId, TaskUpdateDTO dto);

    TaskVO updateStatus(Long taskId, String status);

    TaskVO assign(Long taskId, Long assigneeId);

    void delete(Long taskId);

    Map<String, List<TaskVO>> board(Long projectId);

    List<TaskHistoryVO> history(Long taskId);

    List<TaskCommentVO> listComments(Long taskId);

    List<TaskCommentVO> addComment(Long taskId, CommentCreateDTO dto);

    List<TaskCommentVO> deleteComment(Long taskId, Long commentId);
}
