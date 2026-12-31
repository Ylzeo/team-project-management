package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.tpm.common.ResultCode;
import com.example.tpm.dto.ChangePasswordDTO;
import com.example.tpm.dto.LoginDTO;
import com.example.tpm.dto.RegisterDTO;
import com.example.tpm.entity.SysRole;
import com.example.tpm.entity.SysUser;
import com.example.tpm.entity.SysUserRole;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.SysRoleMapper;
import com.example.tpm.mapper.SysUserMapper;
import com.example.tpm.mapper.SysUserRoleMapper;
import com.example.tpm.security.JwtUtil;
import com.example.tpm.security.LoginUser;
import com.example.tpm.service.AuthService;
import com.example.tpm.vo.LoginVO;
import com.example.tpm.vo.UserInfoVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private static final String DEFAULT_ROLE_CODE = "USER";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthServiceImpl(SysUserMapper userMapper,
                           SysRoleMapper roleMapper,
                           SysUserRoleMapper userRoleMapper,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserInfoVO register(RegisterDTO dto) {
        if (!dto.password().equals(dto.confirmPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "两次输入的密码不一致");
        }

        Long exists = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, dto.username()));
        if (exists != null && exists > 0) {
            throw new BusinessException("用户名已被占用");
        }

        SysUser user = new SysUser();
        user.setUsername(dto.username());

        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setRealName(dto.realName());
        user.setEmail(dto.email());
        user.setPhone(dto.phone());
        user.setStatus(1);
        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {

            throw new BusinessException("用户名已被占用");
        }

        SysRole defaultRole = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE));
        if (defaultRole != null) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(defaultRole.getId());
            userRoleMapper.insert(userRole);
        } else {

            log.warn("默认角色 {} 不存在，请检查 database/init.sql 是否已导入", DEFAULT_ROLE_CODE);
            throw new BusinessException("系统角色数据缺失，请联系管理员");
        }

        log.info("新用户注册成功: id={}, username={}", user.getId(), user.getUsername());

        SysUser saved = userMapper.selectById(user.getId());
        return toUserInfo(saved != null ? saved : user, List.of(DEFAULT_ROLE_CODE));
    }

    @Override
    public LoginVO login(LoginDTO dto) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.username(), dto.password()));
        } catch (BadCredentialsException e) {

            throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        } catch (DisabledException e) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "账号已被停用，请联系管理员");
        }

        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        String token = jwtUtil.generateToken(loginUser);
        log.info("用户登录成功: id={}, username={}", loginUser.getId(), loginUser.getUsername());
        return LoginVO.of(token, jwtUtil.getExpireSeconds(), loadUserInfo(loginUser));
    }

    @Override
    public UserInfoVO currentUser() {
        return loadUserInfo(currentLoginUser());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO dto) {
        LoginUser loginUser = currentLoginUser();

        if (!passwordEncoder.matches(dto.oldPassword(), loginUser.getPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "原密码不正确");
        }
        if (!dto.newPassword().equals(dto.confirmPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "两次输入的新密码不一致");
        }
        if (dto.oldPassword().equals(dto.newPassword())) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "新密码不能与原密码相同");
        }

        SysUser update = new SysUser();
        update.setId(loginUser.getId());
        update.setPassword(passwordEncoder.encode(dto.newPassword()));
        userMapper.updateById(update);
        log.info("用户修改密码成功: id={}", loginUser.getId());
    }

    private LoginUser currentLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    private UserInfoVO loadUserInfo(LoginUser loginUser) {
        SysUser user = userMapper.selectById(loginUser.getId());
        if (user == null) {

            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return toUserInfo(user, loginUser.getRoleCodes());
    }

    private UserInfoVO toUserInfo(SysUser user, List<String> roles) {
        return new UserInfoVO(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getEmail(),
                user.getPhone(),
                user.getStatus(),
                roles,
                user.getCreateTime());
    }
}
