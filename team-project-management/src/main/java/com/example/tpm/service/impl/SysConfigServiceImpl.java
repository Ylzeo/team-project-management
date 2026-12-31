package com.example.tpm.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.tpm.common.ResultCode;
import com.example.tpm.entity.SysConfig;
import com.example.tpm.exception.BusinessException;
import com.example.tpm.mapper.SysConfigMapper;
import com.example.tpm.service.SysConfigService;
import com.example.tpm.vo.ConfigItemVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysConfigServiceImpl implements SysConfigService {

    private static final int MAX_VALUE_LENGTH = 500;
    private static final int MIN_WARNING_THRESHOLD_HOURS = 1;
    private static final int MAX_WARNING_THRESHOLD_HOURS = 720;
    private static final int DEFAULT_WARNING_THRESHOLD_HOURS = 24;
    public static final String WARNING_THRESHOLD_KEY = "warning.threshold.hours";

    private final SysConfigMapper sysConfigMapper;
    private final int fallbackWarningThresholdHours;

    public SysConfigServiceImpl(SysConfigMapper sysConfigMapper,
                                @Value("${tpm.warning-threshold-hours:24}") int fallbackWarningThresholdHours) {
        this.sysConfigMapper = sysConfigMapper;
        this.fallbackWarningThresholdHours =
                isValidWarningThreshold(fallbackWarningThresholdHours)
                        ? fallbackWarningThresholdHours : DEFAULT_WARNING_THRESHOLD_HOURS;
    }

    @Override
    public List<ConfigItemVO> listConfigs() {
        return sysConfigMapper.selectList(Wrappers.<SysConfig>lambdaQuery()
                        .orderByAsc(SysConfig::getConfigKey))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    public String getString(String key, String defaultValue) {
        SysConfig config = selectByKey(key);
        if (config == null || config.getConfigValue() == null) {
            return defaultValue;
        }
        return config.getConfigValue();
    }

    @Override
    public int getInt(String key, int defaultValue) {
        String value = getString(key, null);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {

            return defaultValue;
        }
    }

    @Override
    public int getWarningThresholdHours() {
        int hours = getInt(WARNING_THRESHOLD_KEY, fallbackWarningThresholdHours);
        return isValidWarningThreshold(hours) ? hours : fallbackWarningThresholdHours;
    }

    private boolean isValidWarningThreshold(int hours) {
        return hours >= MIN_WARNING_THRESHOLD_HOURS && hours <= MAX_WARNING_THRESHOLD_HOURS;
    }

    @Override
    @Transactional
    public void updateConfig(String key, String value) {
        if (key == null || key.isBlank()) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), "配置键不能为空");
        }
        SysConfig config = selectByKey(key);
        if (config == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "配置项不存在：" + key);
        }
        String normalized = value == null ? "" : value.trim();
        if (normalized.length() > MAX_VALUE_LENGTH) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(),
                    "配置值长度不能超过 " + MAX_VALUE_LENGTH + " 个字符");
        }
        validateValue(key, normalized);

        SysConfig update = new SysConfig();
        update.setId(config.getId());
        update.setConfigValue(normalized);
        sysConfigMapper.updateById(update);
    }

    private void validateValue(String key, String value) {
        switch (key) {
            case WARNING_THRESHOLD_KEY -> requireIntInRange(key, value, 1, 720, "临期预警阈值需为 1～720 之间的整数（小时）");
            case "task.default.page.size" -> requireIntInRange(key, value, 1, 100, "默认分页大小需为 1～100 之间的整数");
            default -> {

            }
        }
    }

    private void requireIntInRange(String key, String value, int min, int max, String message) {
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), message);
        }
        if (parsed < min || parsed > max) {
            throw new BusinessException(ResultCode.PARAM_ERROR.getCode(), message);
        }
    }

    private SysConfig selectByKey(String key) {
        return sysConfigMapper.selectOne(Wrappers.<SysConfig>lambdaQuery()
                .eq(SysConfig::getConfigKey, key)
                .last("LIMIT 1"));
    }

    private ConfigItemVO toVO(SysConfig config) {
        return new ConfigItemVO(config.getId(),
                config.getConfigKey(),
                config.getConfigValue(),
                config.getConfigName(),
                config.getRemark(),
                config.getUpdateTime());
    }
}
