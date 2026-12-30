package tn.school.absence.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tn.school.absence.domain.rule.InsufficientBalanceRule;
import tn.school.absence.domain.rule.MaxDurationRule;
import tn.school.absence.domain.rule.MissingJustificationRule;
import tn.school.absence.domain.rule.NoticePeriodRule;
import tn.school.absence.domain.rule.OverlapRule;
import tn.school.absence.domain.rule.RuleChecker;

@Configuration
public class RuleConfig {

    @Bean
    RuleChecker ruleChecker() {
        return new RuleChecker(List.of(
            new MaxDurationRule(),
            new NoticePeriodRule(),
            new InsufficientBalanceRule(),
            new OverlapRule(),
            new MissingJustificationRule()
        ));
    }
}
