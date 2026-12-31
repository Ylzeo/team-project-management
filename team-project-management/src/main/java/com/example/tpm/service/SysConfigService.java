package com.example.tpm.service;

import com.example.tpm.vo.ConfigItemVO;

import java.util.List;

public interface SysConfigService {

    List<ConfigItemVO> listConfigs();

    String getString(String key, String defaultValue);

    int getInt(String key, int defaultValue);

    int getWarningThresholdHours();

    void updateConfig(String key, String value);
}
