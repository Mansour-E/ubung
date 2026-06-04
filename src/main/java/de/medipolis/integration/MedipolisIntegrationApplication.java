package de.medipolis.integration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class MedipolisIntegrationApplication {

    public static void main(String[] args) {
        SpringApplication.run(MedipolisIntegrationApplication.class, args);
    }
}
