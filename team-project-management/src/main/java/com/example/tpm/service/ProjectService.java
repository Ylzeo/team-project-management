package com.example.tpm.service;

import com.example.tpm.dto.ProjectCreateDTO;
import com.example.tpm.dto.ProjectMemberAddDTO;
import com.example.tpm.dto.ProjectUpdateDTO;
import com.example.tpm.vo.ProjectVO;
import com.example.tpm.vo.TeamMemberVO;

import java.util.List;

public interface ProjectService {

    ProjectVO create(ProjectCreateDTO dto);

    List<ProjectVO> list(Long teamId);

    ProjectVO detail(Long projectId);

    ProjectVO update(Long projectId, ProjectUpdateDTO dto);

    void delete(Long projectId);

    ProjectVO updateStatus(Long projectId, String status);

    List<TeamMemberVO> listMembers(Long projectId);

    List<TeamMemberVO> addMember(Long projectId, ProjectMemberAddDTO dto);

    List<TeamMemberVO> removeMember(Long projectId, Long userId);
}
