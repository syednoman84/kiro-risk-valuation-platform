package com.riskvaluation.tenantservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

@SpringBootApplication
@ComponentScan(basePackages = "com.riskvaluation.tenantservice")
public class TenantManagementServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TenantManagementServiceApplication.class, args);
    }
}
