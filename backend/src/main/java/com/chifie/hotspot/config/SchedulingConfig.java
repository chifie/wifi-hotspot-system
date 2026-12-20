package com.chifie.hotspot.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Scheduled jobs. Tests switch this off and call the jobs themselves. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "app.scheduling-enabled", matchIfMissing = true)
public class SchedulingConfig {
}
