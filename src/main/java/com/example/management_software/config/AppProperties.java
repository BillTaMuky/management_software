package com.example.management_software.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.util.List;

@ConfigurationProperties("app")
public record AppProperties(Storage storage, Files files, Mail mail) {

    public record Storage(String root) {
    }

    public record Files(DataSize maxBuildSize, DataSize maxAttachmentSize, List<String> buildExtensions) {
    }

    public record Mail(boolean enabled, String from) {
    }
}
