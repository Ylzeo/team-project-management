package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.tpm.common.ResultCode;
import com.example.tpm.entity.SysRole;
import com.example.tpm.entity.SysUser;
import com.example.tpm.entity.SysUserRole;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.SysRoleMapper;
import com.example.tpm.mapper.SysUserMapper;
import com.example.tpm.mapper.SysUserRoleMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.AdminRoleService;
import com.example.tpm.vo.AdminRoleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AdminRoleServiceImpl implements AdminRoleService {

    private static final String ROLE_ADMIN = "ADMIN";

    private static final String ROLE_USER = "USER";

    private static final Set<String> ALLOWED_ROLES = Set.of(ROLE_ADMIN, ROLE_USER);

    private final SysRoleMapper sysRoleMapper;
    private final SysUserMapper sysUserMapper;
    private final SysUserRoleMapper sysUserRoleMapper;

    public AdminRoleServiceImpl(SysRoleMapper sysRoleMapper,
                                SysUserMapper sysUserMapper,
                                SysUserRoleMapper sysUserRoleMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysUserMapper = sysUserMapper;
        this.sysUserRoleMapper = sysUserRoleMapper;
    }

    @Override
    public List<AdminRoleVO> listRoles() {
        return sysRoleMapper.selectRoleSummaries();
    }

    @Override
    @Transactional
    public void setRole(Long userId, String roleCode) {
        String targetRole = roleCode == null ? "" : roleCode.trim().toUpperCase();
        if (!ALLOWED_ROLES.contains(targetRole)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "系统角色只能是 ADMIN 或 USER");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getDeleted())) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }

        Long currentUserId = SecurityUtils.currentUserId();
        if (currentUserId != null && currentUserId.equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "不能修改自己的系统角色，请由其他管理员操作");
        }

        SysRole role = sysRoleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getRoleCode, targetRole)
                .last("LIMIT 1"));
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "角色不存在：" + targetRole);
        }

        List<String> currentRoles = sysRoleMapper.selectRoleCodesByUserId(userId);
        if (currentRoles.size() == 1 && currentRoles.contains(targetRole)) {

            return;
        }

        if (ROLE_USER.equals(targetRole) && currentRoles.contains(ROLE_ADMIN)
                && Integer.valueOf(1).equals(user.getStatus())
                && sysRoleMapper.countEnabledAdmins() <= 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "系统至少需要保留一个可用的管理员账号");
        }

        sysUserRoleMapper.delete(Wrappers.<SysUserRole>lambdaQuery()
                .eq(SysUserRole::getUserId, userId));
        SysUserRole link = new SysUserRole();
        link.setUserId(userId);
        link.setRoleId(role.getId());
        sysUserRoleMapper.insert(link);
    }
}
