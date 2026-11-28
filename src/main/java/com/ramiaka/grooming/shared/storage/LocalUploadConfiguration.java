package com.ramiaka.grooming.shared.storage;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(LocalUploadProperties.class)
public class LocalUploadConfiguration {}
