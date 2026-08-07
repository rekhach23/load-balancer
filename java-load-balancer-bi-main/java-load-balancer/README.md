# Java Load Balancer

This module implements the assignment load balancer using only core Java socket programming.

## Run

Build and run the full stack from the repository root:

```bash
docker compose up --build
```

The public entry point is:

```text
http://localhost:7070
```

## Configuration

Edit `src/main/resources/config.properties` to change the listening port, backend list, and load-balancing algorithm.

Example:

```properties
port=8080
algorithm=ROUND_ROBIN
backends=backend1:7070,backend2:7070,backend3:7070,backend4:7070,backend6:7070
```

Supported algorithms:

- `ROUND_ROBIN`
- `RANDOM`

Changing only the `algorithm` value switches the behavior at startup.

## Class Responsibilities

- `Main.java` loads configuration, chooses the strategy, creates the server, and starts it.
- `LoadBalancerServer.java` opens the `ServerSocket`, accepts clients, and dispatches work to the thread pool.
- `ClientHandler.java` reads the HTTP request, forwards it to a backend, and relays the response to the client.
- `ConfigLoader.java` reads `config.properties` and converts the backend list into model objects.
- `BackendServer.java` stores a backend host and port as an immutable model.
- `strategies/LoadBalancingStrategy.java` defines the backend-selection contract.
- `strategies/RoundRobinStrategy.java` selects backends in a thread-safe round robin order.
- `strategies/RandomStrategy.java` selects a backend randomly.

## Docker

The Docker image uses Eclipse Temurin Java 17, builds the Maven project, and runs the generated jar.
