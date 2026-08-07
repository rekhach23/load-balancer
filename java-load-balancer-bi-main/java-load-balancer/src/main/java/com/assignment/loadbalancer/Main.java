package com.assignment.loadbalancer;

import com.assignment.loadbalancer.strategies.LoadBalancingStrategy;
import com.assignment.loadbalancer.strategies.RandomStrategy;
import com.assignment.loadbalancer.strategies.RoundRobinStrategy;

import java.util.List;
import java.util.Locale;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            ConfigLoader configLoader = new ConfigLoader();
            List<BackendServer> backends = configLoader.getBackends();
            LoadBalancingStrategy strategy = createStrategy(configLoader.getAlgorithm(), backends);

            System.out.println("Selected algorithm: " + configLoader.getAlgorithm());
            System.out.println("Configured backends: " + backends);

            LoadBalancerServer server = new LoadBalancerServer(configLoader.getPort(), strategy);
            server.start();
        } catch (Exception exception) {
            System.err.println("Failed to start the Java load balancer: " + exception.getMessage());
            exception.printStackTrace(System.err);
        }
    }

    private static LoadBalancingStrategy createStrategy(String algorithm, List<BackendServer> backends) {
        String normalizedAlgorithm = algorithm == null ? "ROUND_ROBIN" : algorithm.trim().toUpperCase(Locale.ROOT);

        if ("RANDOM".equals(normalizedAlgorithm)) {
            return new RandomStrategy(backends);
        }

        return new RoundRobinStrategy(backends);
    }
}