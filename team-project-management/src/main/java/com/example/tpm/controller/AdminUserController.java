package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.service.AdminRoleService;
import com.example.tpm.service.AdminUserService;
import com.example.tpm.vo.PageVO;
import com.example.tpm.vo.UserInfoVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AdminUserService adminUserService;

    private final AdminRoleService adminRoleService;

    public AdminUserController(AdminUserService adminUserService, AdminRoleService adminRoleService) {
        this.adminUserService = adminUserService;
        this.adminRoleService = adminRoleService;
    }

    @GetMapping
    public Result<PageVO<UserInfoVO>> page(@RequestParam(defaultValue = "1") long page,
                                           @RequestParam(defaultValue = "10") long size,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        return Result.success(adminUserService.pageUsers(page, size, keyword, status));
    }

    @PutMapping("/{userId}/status")
    public Result<Void> updateStatus(@PathVariable Long userId, @RequestParam Integer status) {
        adminUserService.updateStatus(userId, status);
        return Result.success(status == 1 ? "账号已启用" : "账号已停用", null);
    }

    @PutMapping("/{userId}/reset-password")
    public Result<String> resetPassword(@PathVariable Long userId) {
        String password = adminUserService.resetPassword(userId);
        return Result.success("密码已重置为 " + password, password);
    }

    @PutMapping("/{userId}/role")
    public Result<Void> setRole(@PathVariable Long userId,
                                @RequestParam String roleCode) {
        adminRoleService.setRole(userId, roleCode);
        return Result.success("ADMIN".equalsIgnoreCase(roleCode)
                ? "已授予管理员角色" : "已设为普通用户", null);
    }
}
