package com.example.tpm.service;

import com.example.tpm.vo.AdminRoleVO;

import java.util.List;

public interface AdminRoleService {

    List<AdminRoleVO> listRoles();

    void setRole(Long userId, String roleCode);
}
