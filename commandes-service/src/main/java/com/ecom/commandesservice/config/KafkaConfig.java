package com.ecom.commandesservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Politique d'échec commune : 3 tentatives (1 + 2 réessais) espacées d'1 s,
 * puis le message est abandonné et le suivant est traité. Le
 * {@link DefaultErrorHandler} sans recoverer journalise l'erreur au niveau
 * ERROR avec le topic, la partition et l'offset.
 */
@Configuration
public class KafkaConfig {

    @Bean
    public DefaultErrorHandler errorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(1000L, 2L));
    }
}
