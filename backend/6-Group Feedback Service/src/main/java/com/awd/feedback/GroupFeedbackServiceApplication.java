package com.awd.feedback;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients // active les clients OpenFeign (Atelier 3)
public class GroupFeedbackServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GroupFeedbackServiceApplication.class, args);
    }
}