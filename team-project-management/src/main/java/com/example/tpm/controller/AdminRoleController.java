package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.service.AdminRoleService;
import com.example.tpm.vo.AdminRoleVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/roles")
@PreAuthorize("hasRole('ADMIN')")
public class AdminRoleController {

    private final AdminRoleService adminRoleService;

    public AdminRoleController(AdminRoleService adminRoleService) {
        this.adminRoleService = adminRoleService;
    }

    @GetMapping
    public Result<List<AdminRoleVO>> list() {
        return Result.success(adminRoleService.listRoles());
    }
}
