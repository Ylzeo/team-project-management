package com.example.tpm;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.tpm.mapper")
public class TpmApplication {

    public static void main(String[] args) {
        SpringApplication.run(TpmApplication.class, args);
    }
}
