package com.assignment.loadbalancer.strategies;

import com.assignment.loadbalancer.BackendServer;

import java.util.List;

public final class RoundRobinStrategy implements LoadBalancingStrategy {

    private final List<BackendServer> backends;
    private int currentIndex;

    public RoundRobinStrategy(List<BackendServer> backends) {
        this.backends = List.copyOf(backends);
    }

    @Override
    public synchronized BackendServer getNextServer() {
        if (backends.isEmpty()) {
            throw new IllegalStateException("No backend servers are available");
        }

        BackendServer selectedBackend = backends.get(currentIndex);
        currentIndex = (currentIndex + 1) % backends.size();
        return selectedBackend;
    }
}