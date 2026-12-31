package com.example.tpm.vo;

import java.time.LocalDateTime;

public record ConfigItemVO(Long id,
                           String configKey,
                           String configValue,
                           String configName,
                           String remark,
                           LocalDateTime updateTime) {
}
