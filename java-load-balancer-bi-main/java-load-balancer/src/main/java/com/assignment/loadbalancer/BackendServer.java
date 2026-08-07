package com.assignment.loadbalancer;

public final class BackendServer {

    private final String host;
    private final int port;

    public BackendServer(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    @Override
    public String toString() {
        return host + ":" + port;
    }
}