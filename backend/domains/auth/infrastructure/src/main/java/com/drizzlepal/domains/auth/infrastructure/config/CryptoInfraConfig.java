package com.drizzlepal.domains.auth.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

@Configuration
public class CryptoInfraConfig {

    @Bean
    public KeyPair rsaKeyPair() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        return kpg.generateKeyPair();
    }

    @Bean
    public RSAPublicKey rsaPublicKey(KeyPair kp) {
        return (RSAPublicKey) kp.getPublic();
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(KeyPair kp) {
        return (RSAPrivateKey) kp.getPrivate();
    }
}