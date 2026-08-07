# load-balancer-demo

### Java Load Balancer + Multiple Backends

```
docker-compose up --build
```

### Open in Browser
http://localhost:7070

The Java load balancer listens on port 8080 inside its container and is exposed on host port 7070. The backend list and balancing algorithm are controlled from `java-load-balancer/src/main/resources/config.properties`.

For a module-specific overview, see `java-load-balancer/README.md`.

To switch algorithms, change:

```properties
algorithm=ROUND_ROBIN
```

to:

```properties
algorithm=RANDOM
```