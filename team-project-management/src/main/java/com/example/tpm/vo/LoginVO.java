package com.example.tpm.vo;

public record LoginVO(
        String token,
        String tokenType,
        Long expiresIn,
        UserInfoVO user
) {
    public static LoginVO of(String token, long expiresInSeconds, UserInfoVO user) {
        return new LoginVO(token, "Bearer", expiresInSeconds, user);
    }
}
