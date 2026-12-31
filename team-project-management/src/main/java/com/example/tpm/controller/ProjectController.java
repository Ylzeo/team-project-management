package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.dto.ProjectCreateDTO;
import com.example.tpm.dto.ProjectMemberAddDTO;
import com.example.tpm.dto.ProjectUpdateDTO;
import com.example.tpm.service.ProjectService;
import com.example.tpm.vo.ProjectVO;
import com.example.tpm.vo.TeamMemberVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    public Result<ProjectVO> create(@Valid @RequestBody ProjectCreateDTO dto) {
        return Result.success("项目创建成功", projectService.create(dto));
    }

    @GetMapping
    public Result<List<ProjectVO>> list(@RequestParam(value = "teamId", required = false) Long teamId) {
        return Result.success(projectService.list(teamId));
    }

    @GetMapping("/{projectId}")
    public Result<ProjectVO> detail(@PathVariable("projectId") Long projectId) {
        return Result.success(projectService.detail(projectId));
    }

    @PutMapping("/{projectId}")
    public Result<ProjectVO> update(@PathVariable("projectId") Long projectId,
                                    @Valid @RequestBody ProjectUpdateDTO dto) {
        return Result.success("项目修改成功", projectService.update(projectId, dto));
    }

    @DeleteMapping("/{projectId}")
    public Result<Void> delete(@PathVariable("projectId") Long projectId) {
        projectService.delete(projectId);
        return Result.success("项目已删除", null);
    }

    @PutMapping("/{projectId}/status")
    public Result<ProjectVO> updateStatus(@PathVariable("projectId") Long projectId,
                                          @RequestParam("status") String status) {
        return Result.success("项目状态已更新", projectService.updateStatus(projectId, status));
    }

    @GetMapping("/{projectId}/members")
    public Result<List<TeamMemberVO>> listMembers(@PathVariable("projectId") Long projectId) {
        return Result.success(projectService.listMembers(projectId));
    }

    @PostMapping("/{projectId}/members")
    public Result<List<TeamMemberVO>> addMember(@PathVariable("projectId") Long projectId,
                                                @Valid @RequestBody ProjectMemberAddDTO dto) {
        return Result.success("已添加到项目", projectService.addMember(projectId, dto));
    }

    @DeleteMapping("/{projectId}/members/{userId}")
    public Result<List<TeamMemberVO>> removeMember(@PathVariable("projectId") Long projectId,
                                                   @PathVariable("userId") Long userId) {
        return Result.success("已从项目移除", projectService.removeMember(projectId, userId));
    }
}
