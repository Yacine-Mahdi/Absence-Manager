package tn.school.absence.storage;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

/** S3 client pointed at RustFS (or any S3-compatible server). */
@Configuration
public class StorageConfig {

    @Bean
    S3Client s3Client(@Value("${app.storage.endpoint}") String endpoint,
                      @Value("${app.storage.access-key}") String accessKey,
                      @Value("${app.storage.secret-key}") String secretKey,
                      @Value("${app.storage.region}") String region) {
        return S3Client.builder()
            .endpointOverride(URI.create(endpoint))
            .region(Region.of(region))
            .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)))
            // Path-style (http://host:9000/bucket/key): required for a local S3-compatible server.
            .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
            // Newer SDKs add extra checksums by default, which some S3-compatible servers reject.
            .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
            .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
            .build();
    }
}
