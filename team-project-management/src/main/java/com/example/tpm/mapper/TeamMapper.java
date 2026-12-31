package com.example.tpm.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.tpm.entity.Team;
import com.example.tpm.vo.TeamVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TeamMapper extends BaseMapper<Team> {

    List<TeamVO> selectMyTeams(@Param("userId") Long userId);

    TeamVO selectTeamDetail(@Param("teamId") Long teamId, @Param("userId") Long userId);
}
