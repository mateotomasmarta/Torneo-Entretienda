package com.lairen.torneo.service.sync;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Activa @Scheduled solo si la sincronización automática está habilitada. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "torneo.sync", name = "habilitada", havingValue = "true", matchIfMissing = true)
public class ProgramacionConfig {
}
