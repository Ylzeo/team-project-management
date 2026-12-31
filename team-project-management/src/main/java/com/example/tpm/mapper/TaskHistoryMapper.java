package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.TaskHistory;
import com.example.tpm.vo.TaskHistoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskHistoryMapper extends BaseMapper<TaskHistory> {

    List<TaskHistoryVO> selectHistory(@Param("taskId") Long taskId);
}
