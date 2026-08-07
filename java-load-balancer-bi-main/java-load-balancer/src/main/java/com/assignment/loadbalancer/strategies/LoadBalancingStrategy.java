package com.assignment.loadbalancer.strategies;

import com.assignment.loadbalancer.BackendServer;

public interface LoadBalancingStrategy {

    BackendServer getNextServer();
}