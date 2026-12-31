package com.example.tpm.service;

import com.example.tpm.vo.MemberLoadVO;
import com.example.tpm.vo.ProjectStatsVO;
import com.example.tpm.vo.TeamStatsVO;
import com.example.tpm.vo.WarningTaskVO;

import java.util.List;

public interface StatsService {

    ProjectStatsVO projectStats(Long projectId);

    List<MemberLoadVO> memberLoad(Long projectId);

    TeamStatsVO teamStats(Long teamId);

    List<WarningTaskVO> projectWarnings(Long projectId);

    List<WarningTaskVO> teamWarnings(Long teamId);

    List<WarningTaskVO> myWarnings();
}
