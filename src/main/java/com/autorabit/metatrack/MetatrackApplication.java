package com.autorabit.metatrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Metadata Change Tracker application.
 * <p>
 * A production-grade mini version-control system for structured JSON metadata,
 * designed to mirror AutoRABIT's core DevSecOps use-case of tracking metadata
 * changes across Salesforce org environments.
 * </p>
 */
@SpringBootApplication
public class MetatrackApplication {

    public static void main(String[] args) {
        SpringApplication.run(MetatrackApplication.class, args);
    }
}
