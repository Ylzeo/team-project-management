package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.tpm.common.ResultCode;
import com.example.tpm.entity.SysUser;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.SysRoleMapper;
import com.example.tpm.mapper.SysUserMapper;
import com.example.tpm.security.SecurityUtils;
import com.example.tpm.service.AdminUserService;
import com.example.tpm.vo.PageVO;
import com.example.tpm.vo.UserInfoVO;
import com.example.tpm.vo.UserRoleCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserServiceImpl.class);

    private static final String DEFAULT_PASSWORD = "123456";

    private static final long MAX_PAGE_SIZE = 100;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminUserServiceImpl(SysUserMapper userMapper,
                                SysRoleMapper roleMapper,
                                PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PageVO<UserInfoVO> pageUsers(long page, long size, String keyword, Integer status) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();

            wrapper.and(w -> w.like(SysUser::getUsername, kw)
                    .or().like(SysUser::getRealName, kw)
                    .or().like(SysUser::getEmail, kw));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByAsc(SysUser::getId);

        Page<SysUser> result = userMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<SysUser> users = result.getRecords();
        if (users.isEmpty()) {
            return PageVO.of(List.of(), result.getTotal(), safePage, safeSize);
        }

        Map<Long, List<String>> roleMap = roleMapper
                .selectRoleCodesByUserIds(users.stream().map(SysUser::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(
                        UserRoleCode::userId,
                        Collectors.mapping(UserRoleCode::roleCode, Collectors.toList())));

        List<UserInfoVO> records = users.stream()
                .map(user -> new UserInfoVO(
                        user.getId(),
                        user.getUsername(),
                        user.getRealName(),
                        user.getEmail(),
                        user.getPhone(),
                        user.getStatus(),
                        roleMap.getOrDefault(user.getId(), List.of()),
                        user.getCreateTime()))
                .toList();

        return PageVO.of(records, result.getTotal(), safePage, safeSize);
    }

    @Override
    public void updateStatus(Long userId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "状态只能是 0（停用）或 1（启用）");
        }
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }
        if (status == 0) {
            if (userId.equals(SecurityUtils.currentUserId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "不能停用自己的账号");
            }
            boolean targetIsAdmin = roleMapper.selectRoleCodesByUserId(userId).contains("ADMIN");
            if (targetIsAdmin && roleMapper.countEnabledAdmins() <= 1) {
                throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "系统至少需要保留一个可用的管理员账号");
            }
        }

        SysUser update = new SysUser();
        update.setId(userId);
        update.setStatus(status);
        userMapper.updateById(update);
        log.info("管理员修改账号状态: operator={}, target={}, status={}",
                SecurityUtils.currentUserId(), userId, status);
    }

    @Override
    public String resetPassword(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "用户不存在");
        }

        SysUser update = new SysUser();
        update.setId(userId);
        update.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        userMapper.updateById(update);
        log.info("管理员重置密码: operator={}, target={}",
                SecurityUtils.currentUserId(), userId);
        return DEFAULT_PASSWORD;
    }
}
