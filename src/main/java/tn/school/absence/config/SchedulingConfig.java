package tn.school.absence.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Without this, @Scheduled methods (the outbox worker) never run.
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
