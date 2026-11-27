package com.ramiaka.grooming;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RamiakaGroomingApplication {

    public static void main(String[] args) {
        SpringApplication.run(RamiakaGroomingApplication.class, args);
    }
}
