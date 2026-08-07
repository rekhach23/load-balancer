package com.assignment.loadbalancer;

import com.assignment.loadbalancer.strategies.LoadBalancingStrategy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class LoadBalancerServer {

    private final int port;
    private final LoadBalancingStrategy strategy;
    private final ExecutorService executorService;

    public LoadBalancerServer(int port, LoadBalancingStrategy strategy) {
        this.port = port;
        this.strategy = strategy;
        this.executorService = Executors.newFixedThreadPool(Math.max(8, Runtime.getRuntime().availableProcessors() * 4));
    }

    public void start() {
        System.out.println("Java load balancer starting on port " + port);

        try (ServerSocket serverSocket = new ServerSocket()) {
            serverSocket.setReuseAddress(true);
            serverSocket.bind(new InetSocketAddress(port));

            while (!Thread.currentThread().isInterrupted()) {
                Socket clientSocket = serverSocket.accept();
                clientSocket.setTcpNoDelay(true);
                executorService.submit(new ClientHandler(clientSocket, strategy));
            }
        } catch (IOException exception) {
            System.err.println("Load balancer stopped because of an I/O error: " + exception.getMessage());
        } finally {
            shutdownExecutorService();
        }
    }

    private void shutdownExecutorService() {
        executorService.shutdownNow();
    }
}