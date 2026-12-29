package tn.school.absence.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.containers.MySQLContainer;
import tn.school.absence.storage.FileStorage;
import tn.school.absence.storage.InMemoryFileStorage;

@TestConfiguration(proxyBeanMethods = false)
public class IntegrationTestConfig {

    // Spring caches the test context, so every @IntegrationTest class reuses this one container.
    @Bean
    @ServiceConnection
    MySQLContainer<?> mysql() {
        return new MySQLContainer<>("mysql:8.4");
    }

    @Bean
    @Primary
    TestClock testClock() {
        return new TestClock();
    }

    @Bean
    @Primary
    FileStorage inMemoryFileStorage() {
        return new InMemoryFileStorage();
    }
}
