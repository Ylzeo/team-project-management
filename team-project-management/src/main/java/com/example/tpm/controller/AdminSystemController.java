package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.dto.ConfigUpdateDTO;
import com.example.tpm.service.SysConfigService;
import com.example.tpm.service.SystemStatusService;
import com.example.tpm.vo.ConfigItemVO;
import com.example.tpm.vo.SystemStatusVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemController {

    private final SystemStatusService systemStatusService;

    private final SysConfigService sysConfigService;

    public AdminSystemController(SystemStatusService systemStatusService,
                                 SysConfigService sysConfigService) {
        this.systemStatusService = systemStatusService;
        this.sysConfigService = sysConfigService;
    }

    @GetMapping("/system/status")
    public Result<SystemStatusVO> status() {
        return Result.success(systemStatusService.currentStatus());
    }

    @GetMapping("/config")
    public Result<List<ConfigItemVO>> listConfigs() {
        return Result.success(sysConfigService.listConfigs());
    }

    @PutMapping("/config")
    public Result<Void> updateConfig(@Valid @RequestBody ConfigUpdateDTO dto) {
        sysConfigService.updateConfig(dto.configKey(), dto.configValue());
        return Result.success("配置已保存", null);
    }
}
