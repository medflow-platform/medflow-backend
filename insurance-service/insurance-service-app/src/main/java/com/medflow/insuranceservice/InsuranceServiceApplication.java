package com.medflow.insuranceservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableJpaRepositories(basePackages = "com.medflow.insuranceservice.repository")
@EnableScheduling
public class InsuranceServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InsuranceServiceApplication.class, args);
    }

    @org.springframework.context.annotation.Bean
    public org.springframework.boot.CommandLineRunner schemaPatcher(org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                jdbcTemplate.execute("ALTER TABLE patient_insurance_registrations MODIFY COLUMN status VARCHAR(255);");
                System.out.println("✅ Database schema patched: status column is now VARCHAR(255)");
            } catch (Exception e) {
                System.out.println("⚠️ Could not patch schema (it may already be correct): " + e.getMessage());
            }
        };
    }
}