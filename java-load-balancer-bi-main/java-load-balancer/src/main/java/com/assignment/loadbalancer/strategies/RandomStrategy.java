package com.assignment.loadbalancer.strategies;

import com.assignment.loadbalancer.BackendServer;

import java.util.List;
import java.util.Random;

public final class RandomStrategy implements LoadBalancingStrategy {

    private final List<BackendServer> backends;
    private final Random random;

    public RandomStrategy(List<BackendServer> backends) {
        this.backends = List.copyOf(backends);
        this.random = new Random();
    }

    @Override
    public BackendServer getNextServer() {
        if (backends.isEmpty()) {
            throw new IllegalStateException("No backend servers are available");
        }

        return backends.get(random.nextInt(backends.size()));
    }
}