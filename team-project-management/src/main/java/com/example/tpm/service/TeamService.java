package com.example.tpm.service;

import com.example.tpm.dto.TeamCreateDTO;
import com.example.tpm.dto.TeamJoinDTO;
import com.example.tpm.dto.TeamUpdateDTO;
import com.example.tpm.entity.TeamMember;
import com.example.tpm.vo.TeamMemberVO;
import com.example.tpm.vo.TeamVO;

import java.util.List;

public interface TeamService {

    TeamVO create(TeamCreateDTO dto);

    List<TeamVO> myTeams();

    TeamVO detail(Long teamId);

    TeamVO update(Long teamId, TeamUpdateDTO dto);

    void dissolve(Long teamId);

    TeamVO joinByInviteCode(TeamJoinDTO dto);

    List<TeamMemberVO> members(Long teamId);

    void removeMember(Long teamId, Long userId);

    void transferOwner(Long teamId, Long newOwnerId);

    TeamMember requireMember(Long teamId);
}
