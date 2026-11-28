package com.esprit.gateway;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

// Q3 (MS6 - Sarra) : algorithme Random pour group-feedback-service
// (reutilise RandomLoadBalancerConfig ; les autres services gardent leur configuration)
@Configuration
@LoadBalancerClient(name = "group-feedback-service", configuration = RandomLoadBalancerConfig.class)
public class GroupFeedbackLoadBalancerConfig {
}