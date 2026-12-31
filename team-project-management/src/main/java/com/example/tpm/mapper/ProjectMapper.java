package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.Project;
import com.example.tpm.vo.ProjectVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProjectMapper extends BaseMapper<Project> {

    List<ProjectVO> selectByTeam(@Param("teamId") Long teamId, @Param("userId") Long userId);

    List<ProjectVO> selectByTeam(@Param("teamId") Long teamId, @Param("userId") Long userId,
                                 @Param("thresholdHours") int thresholdHours);

    List<ProjectVO> selectByUser(@Param("userId") Long userId);

    List<ProjectVO> selectByUser(@Param("userId") Long userId, @Param("thresholdHours") int thresholdHours);

    ProjectVO selectProjectDetail(@Param("projectId") Long projectId, @Param("userId") Long userId,
                                  @Param("thresholdHours") int thresholdHours);
}
