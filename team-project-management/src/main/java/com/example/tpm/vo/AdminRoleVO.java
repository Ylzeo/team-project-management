package com.example.tpm.vo;

public record AdminRoleVO(Long id,
                          String roleCode,
                          String roleName,
                          String description,
                          Long userCount) {
}
