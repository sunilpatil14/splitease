package com.splitease.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

@Configuration
@EnableAsync
public class AsyncConfig {
    // Enables @Async methods (see NotificationService) to run on a background
    // thread, so sending an email never slows down or blocks the API response.
}
