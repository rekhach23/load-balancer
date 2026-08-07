package com.assignment.loadbalancer;

import com.assignment.loadbalancer.strategies.LoadBalancingStrategy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ClientHandler implements Runnable {

    private static final byte[] REQUEST_SEPARATOR = "\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1);
    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int SOCKET_READ_TIMEOUT_MILLIS = 30000;

    private final Socket clientSocket;
    private final LoadBalancingStrategy strategy;

    public ClientHandler(Socket clientSocket, LoadBalancingStrategy strategy) {
        this.clientSocket = clientSocket;
        this.strategy = strategy;
    }

    @Override
    public void run() {
        Socket socket = clientSocket;

        try {
            socket.setSoTimeout(SOCKET_READ_TIMEOUT_MILLIS);

            byte[] requestBytes = readHttpRequest(socket.getInputStream());
            if (requestBytes == null) {
                return;
            }

            BackendServer backendServer = strategy.getNextServer();
            System.out.println("Forwarding request to backend " + backendServer);

            try (Socket backendSocket = new Socket()) {
                backendSocket.connect(new InetSocketAddress(backendServer.getHost(), backendServer.getPort()), CONNECT_TIMEOUT_MILLIS);
                backendSocket.setSoTimeout(SOCKET_READ_TIMEOUT_MILLIS);

                OutputStream backendOutput = backendSocket.getOutputStream();
                backendOutput.write(requestBytes);
                backendOutput.flush();
                backendSocket.shutdownOutput();

                try (InputStream backendInput = backendSocket.getInputStream();
                     OutputStream clientOutput = socket.getOutputStream()) {
                    copyStream(backendInput, clientOutput);
                    clientOutput.flush();
                }
            }
        } catch (Exception exception) {
            System.err.println("Client handling failed: " + exception.getMessage());
            sendBadGateway(socket);
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
                // The socket may already be closed by the client or by a previous failure.
            }
        }
    }

    private byte[] readHttpRequest(InputStream inputStream) throws IOException {
        ByteArrayOutputStream headerBuffer = new ByteArrayOutputStream();
        int matchedBytes = 0;

        while (true) {
            int nextByte = inputStream.read();
            if (nextByte == -1) {
                if (headerBuffer.size() == 0) {
                    return null;
                }
                throw new IOException("Unexpected end of stream while reading request headers");
            }

            headerBuffer.write(nextByte);

            if (nextByte == (REQUEST_SEPARATOR[matchedBytes] & 0xFF)) {
                matchedBytes++;
                if (matchedBytes == REQUEST_SEPARATOR.length) {
                    break;
                }
            } else {
                matchedBytes = nextByte == (REQUEST_SEPARATOR[0] & 0xFF) ? 1 : 0;
            }
        }

        String headerText = headerBuffer.toString(StandardCharsets.ISO_8859_1);
        int headerEndIndex = headerText.indexOf("\r\n\r\n");
        if (headerEndIndex < 0) {
            throw new IOException("Invalid HTTP request headers");
        }

        String headerSection = headerText.substring(0, headerEndIndex);
        String[] headerLines = headerSection.split("\r\n");
        if (headerLines.length == 0) {
            throw new IOException("HTTP request line is missing");
        }

        Map<String, String> headerMap = new LinkedHashMap<>();
        List<String> preservedHeaders = new ArrayList<>();
        for (int i = 1; i < headerLines.length; i++) {
            String line = headerLines[i];
            int separatorIndex = line.indexOf(':');
            if (separatorIndex <= 0) {
                continue;
            }

            String headerName = line.substring(0, separatorIndex).trim();
            String headerValue = line.substring(separatorIndex + 1).trim();
            headerMap.put(headerName.toLowerCase(Locale.ROOT), headerValue);

            String lowerCaseHeaderName = headerName.toLowerCase(Locale.ROOT);
            if (!"connection".equals(lowerCaseHeaderName) && !"proxy-connection".equals(lowerCaseHeaderName)) {
                preservedHeaders.add(headerName + ": " + headerValue);
            }
        }

        byte[] bodyBytes = readRequestBody(inputStream, headerMap);
        return buildForwardRequest(headerLines[0], preservedHeaders, bodyBytes);
    }

    private byte[] readRequestBody(InputStream inputStream, Map<String, String> headerMap) throws IOException {
        String contentLengthValue = headerMap.get("content-length");
        if (contentLengthValue == null) {
            return new byte[0];
        }

        int contentLength;
        try {
            contentLength = Integer.parseInt(contentLengthValue);
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid Content-Length value: " + contentLengthValue, exception);
        }

        if (contentLength == 0) {
            return new byte[0];
        }

        byte[] bodyBytes = inputStream.readNBytes(contentLength);
        if (bodyBytes.length != contentLength) {
            throw new IOException("Unexpected end of stream while reading request body");
        }

        return bodyBytes;
    }

    private byte[] buildForwardRequest(String requestLine, List<String> preservedHeaders, byte[] bodyBytes) {
        StringBuilder requestBuilder = new StringBuilder();
        requestBuilder.append(requestLine).append("\r\n");

        for (String header : preservedHeaders) {
            requestBuilder.append(header).append("\r\n");
        }

        // Closing the backend connection keeps the socket relay simple and reliable.
        requestBuilder.append("Connection: close\r\n\r\n");

        ByteArrayOutputStream requestBytes = new ByteArrayOutputStream();
        requestBytes.writeBytes(requestBuilder.toString().getBytes(StandardCharsets.ISO_8859_1));
        requestBytes.writeBytes(bodyBytes);
        return requestBytes.toByteArray();
    }

    private void copyStream(InputStream inputStream, OutputStream outputStream) throws IOException {
        byte[] buffer = new byte[8192];
        int bytesRead;

        while ((bytesRead = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, bytesRead);
        }
    }

    private void sendBadGateway(Socket socket) {
        try {
            OutputStream outputStream = socket.getOutputStream();
            String responseBody = "<h1>502 Bad Gateway</h1><p>Unable to reach a backend server.</p>";
            String response = "HTTP/1.1 502 Bad Gateway\r\n" +
                    "Content-Type: text/html; charset=UTF-8\r\n" +
                    "Content-Length: " + responseBody.getBytes(StandardCharsets.UTF_8).length + "\r\n" +
                    "Connection: close\r\n\r\n" +
                    responseBody;
            outputStream.write(response.getBytes(StandardCharsets.UTF_8));
            outputStream.flush();
        } catch (IOException ignored) {
            // The client socket may already be closed, so there is nothing else to do here.
        }
    }
}