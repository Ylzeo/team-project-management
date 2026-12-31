package com.example.tpm.controller;

import com.example.tpm.common.Result;
import com.example.tpm.common.ResultCode;
import com.example.tpm.exception.BusinessException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    @GetMapping("/success")
    public Result<String> success() {
        return Result.success("这是一条成功响应", "Hello TPM");
    }

    @GetMapping("/business-error")
    public Result<Void> businessError() {
        throw new BusinessException("模拟业务失败：任务不存在");
    }

    @GetMapping("/unauthorized")
    public Result<Void> unauthorized() {
        throw new BusinessException(ResultCode.UNAUTHORIZED);
    }

    @GetMapping("/param")
    public Result<String> param(@RequestParam("name") String name) {
        return Result.success("收到参数：" + name);
    }

    @GetMapping("/system-error")
    public Result<Void> systemError() {
        throw new IllegalStateException("模拟系统内部错误：运行时异常");
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin-only")
    public Result<String> adminOnly() {
        return Result.success("你是管理员，可以访问该接口");
    }
}
