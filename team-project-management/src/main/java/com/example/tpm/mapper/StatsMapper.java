package com.example.tpm.mapper;

import com.example.tpm.vo.MemberLoadVO;
import com.example.tpm.vo.ProjectStatsVO;
import com.example.tpm.vo.TeamStatsVO;
import com.example.tpm.vo.WarningTaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StatsMapper {

    ProjectStatsVO selectProjectStats(@Param("projectId") Long projectId,
                                      @Param("thresholdHours") int thresholdHours);

    List<MemberLoadVO> selectMemberLoad(@Param("projectId") Long projectId);

    TeamStatsVO selectTeamStats(@Param("teamId") Long teamId);

    List<WarningTaskVO> selectProjectWarnings(@Param("projectId") Long projectId,
                                              @Param("thresholdHours") int thresholdHours);

    List<WarningTaskVO> selectTeamWarnings(@Param("teamId") Long teamId,
                                           @Param("thresholdHours") int thresholdHours);

    List<WarningTaskVO> selectMyWarnings(@Param("userId") Long userId,
                                         @Param("thresholdHours") int thresholdHours);
}
