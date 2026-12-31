package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.Task;
import com.example.tpm.vo.TaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskMapper extends BaseMapper<Task> {

    List<TaskVO> selectTaskList(@Param("projectId") Long projectId,
                                @Param("status") String status,
                                @Param("assigneeId") Long assigneeId,
                                @Param("keyword") String keyword,
                                @Param("thresholdHours") int thresholdHours);

    List<TaskVO> selectMyTasks(@Param("userId") Long userId,
                               @Param("status") String status,
                               @Param("thresholdHours") int thresholdHours);

    TaskVO selectTaskDetail(@Param("taskId") Long taskId, @Param("thresholdHours") int thresholdHours);
}
