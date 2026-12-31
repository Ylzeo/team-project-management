package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.TaskComment;
import com.example.tpm.vo.TaskCommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TaskCommentMapper extends BaseMapper<TaskComment> {

    List<TaskCommentVO> selectComments(@Param("taskId") Long taskId);
}
