package com.ramiaka.grooming.shared.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ramiaka.uploads")
public class LocalUploadProperties {

    /** Root directory for MVP local files (relative or absolute). */
    private String baseDir = "./uploads";

    public String getBaseDir() {
        return baseDir;
    }

    public void setBaseDir(String baseDir) {
        this.baseDir = baseDir;
    }
}
