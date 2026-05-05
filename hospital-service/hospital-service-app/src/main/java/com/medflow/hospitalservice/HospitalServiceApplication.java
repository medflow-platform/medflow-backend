package com.medflow.hospitalservice;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication(scanBasePackages = "com.medflow")
@EnableDiscoveryClient
public class HospitalServiceApplication {

    public static void main(String[] args) {
        // Load .env variables into system properties so Spring Boot can resolve them
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        dotenv.entries().forEach(entry -> System.setProperty(entry.getKey(), entry.getValue()));
        
        SpringApplication.run(HospitalServiceApplication.class, args);
    }
}
