package com.example.tpm.service;

import com.example.tpm.dto.ChangePasswordDTO;
import com.example.tpm.dto.LoginDTO;
import com.example.tpm.dto.RegisterDTO;
import com.example.tpm.vo.LoginVO;
import com.example.tpm.vo.UserInfoVO;

public interface AuthService {

    UserInfoVO register(RegisterDTO dto);

    LoginVO login(LoginDTO dto);

    UserInfoVO currentUser();

    void changePassword(ChangePasswordDTO dto);
}
