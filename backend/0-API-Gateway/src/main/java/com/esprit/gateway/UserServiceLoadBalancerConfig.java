package com.esprit.gateway;

import org.springframework.cloud.loadbalancer.annotation.LoadBalancerClient;
import org.springframework.context.annotation.Configuration;

// MS2 - User / Profiling : algorithme Random pour user-service
// (reutilise RandomLoadBalancerConfig ; les autres services gardent leur configuration)
@Configuration
@LoadBalancerClient(name = "user-service", configuration = RandomLoadBalancerConfig.class)
public class UserServiceLoadBalancerConfig {
}
