package com.restosuite;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RestoSuiteApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestoSuiteApplication.class, args);
    }
}
