package tn.school.absence.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.school.absence.domain.rule.*;

@Configuration
public class RuleConfig {
    @Bean
    RuleChecker ruleChecker() {
        return new RuleChecker(List.of(new NoticePeriodRule(), new MaxDurationRule()));
    }
}