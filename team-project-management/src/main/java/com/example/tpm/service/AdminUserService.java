package com.example.tpm.service;

import com.example.tpm.vo.PageVO;
import com.example.tpm.vo.UserInfoVO;

public interface AdminUserService {

    PageVO<UserInfoVO> pageUsers(long page, long size, String keyword, Integer status);

    void updateStatus(Long userId, Integer status);

    String resetPassword(Long userId);
}
