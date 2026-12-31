package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.dto.TeamCreateDTO;
import com.example.tpm.dto.TeamJoinDTO;
import com.example.tpm.dto.TeamUpdateDTO;
import com.example.tpm.service.TeamService;
import com.example.tpm.vo.TeamMemberVO;
import com.example.tpm.vo.TeamVO;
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
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    public Result<TeamVO> create(@Valid @RequestBody TeamCreateDTO dto) {
        return Result.success("团队创建成功", teamService.create(dto));
    }

    @GetMapping
    public Result<List<TeamVO>> myTeams() {
        return Result.success(teamService.myTeams());
    }

    @PostMapping("/join")
    public Result<TeamVO> join(@Valid @RequestBody TeamJoinDTO dto) {
        return Result.success("加入团队成功", teamService.joinByInviteCode(dto));
    }

    @GetMapping("/{teamId}")
    public Result<TeamVO> detail(@PathVariable Long teamId) {
        return Result.success(teamService.detail(teamId));
    }

    @PutMapping("/{teamId}")
    public Result<TeamVO> update(@PathVariable Long teamId, @Valid @RequestBody TeamUpdateDTO dto) {
        return Result.success("团队信息已更新", teamService.update(teamId, dto));
    }

    @DeleteMapping("/{teamId}")
    public Result<Void> dissolve(@PathVariable Long teamId) {
        teamService.dissolve(teamId);
        return Result.success("团队已解散", null);
    }

    @GetMapping("/{teamId}/members")
    public Result<List<TeamMemberVO>> members(@PathVariable Long teamId) {
        return Result.success(teamService.members(teamId));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    public Result<Void> removeMember(@PathVariable Long teamId, @PathVariable Long userId) {
        teamService.removeMember(teamId, userId);
        return Result.success("已移除该成员", null);
    }

    @PostMapping("/{teamId}/transfer-owner")
    public Result<Void> transferOwner(@PathVariable Long teamId, @RequestParam Long userId) {
        teamService.transferOwner(teamId, userId);
        return Result.success("负责人已转让", null);
    }
}
