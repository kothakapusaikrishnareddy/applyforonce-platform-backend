package com.applyforonce.tracker.config;

import java.time.Duration;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.applyforonce.tracker.ai.ClaudeJobMatcher;
import com.applyforonce.tracker.ai.JobMatcher;
import com.applyforonce.tracker.ai.JobMatcherException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

@Configuration
public class JobMatcherConfig {

    @Bean
    public JobMatcher jobMatcher(
        @Value("${app.ai.api-key}") String apiKey,
        @Value("${app.ai.model}") String model) {

        if (apiKey.isBlank()) {
            return (resume, jobTitle, jobDescription) -> {
                throw new JobMatcherException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI matching is not set up. Set ANTHROPIC_API_KEY", null);
            };
        }
        // The SDK retries failed calls twice by itself.
        return new ClaudeJobMatcher(AnthropicOkHttpClient.builder()
            .apiKey(apiKey)
            .timeout(Duration.ofMinutes(2))
            .build(), model);
    }
}
