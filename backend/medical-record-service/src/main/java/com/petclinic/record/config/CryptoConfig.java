package com.petclinic.record.config;

import com.petclinic.record.crypto.AesGcmCipher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 加密组件配置：从环境变量读取 Base64 编码的 32 字节密钥。
 */
@Configuration
public class CryptoConfig {

    @Value("${petclinic.crypto.key}")
    private String base64Key;

    @Bean
    public AesGcmCipher aesGcmCipher() {
        byte[] rawKey = Base64.getDecoder().decode(base64Key);
        return new AesGcmCipher(rawKey);
    }
}
