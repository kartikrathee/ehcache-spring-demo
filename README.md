# Ehcache Spring Boot Demo

A comprehensive Spring Boot application demonstrating Ehcache integration for performance optimization through caching.

## Features

- **Java-based Ehcache Configuration**: No XML files required - all configuration done programmatically
- **Multiple Cache Regions**: Different caches with varying TTL and size configurations
- **Performance Demonstration**: Simulated slow operations with timing measurements
- **REST API**: Endpoints to test caching functionality
- **Cache Monitoring**: Performance metrics and cache statistics
- **Spring Cache Abstraction**: Uses `@Cacheable` annotations for seamless caching

## Project Structure

```
ehcache-spring-demo/
├── pom.xml
├── README.md
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── example/
│                   └── cache/
│                       └── EhcacheSpringApplication.java
```

## Prerequisites

- Java 11 or higher
- Maven 3.6 or higher

## Getting Started

### 1. Clone and Navigate to Project

```bash
cd task-79
```

### 2. Compile the Project

```bash
mvn clean compile
```

### 3. Run the Application

```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

### 4. Alternative: Run with JAR

```bash
mvn clean package
java -jar target/ehcache-spring-demo-1.0.0.jar
```

## Testing the Cache

### Available Endpoints

| Endpoint                  | Description                    | Cache Region                            |
| ------------------------- | ------------------------------ | --------------------------------------- |
| `GET /user/{id}`          | Test user caching              | userCache (10 min TTL, 100 entries)     |
| `GET /product/{name}`     | Test product caching           | productCache (5 min TTL, 50 entries)    |
| `GET /stats/{reportType}` | Test statistics caching        | statisticsCache (2 min TTL, 20 entries) |
| `GET /cache/metrics`      | View cache performance metrics | -                                       |
| `GET /health`             | Application health check       | -                                       |

### Testing Cache Performance

1. **Test User Caching:**

   ```bash
   curl http://localhost:8080/user/1
   ```

   - First call: ~2 seconds (database simulation)
   - Subsequent calls: <100ms (retrieved from cache)

2. **Test Product Caching:**

   ```bash
   curl http://localhost:8080/product/laptop
   ```

   - First call: ~3 seconds (API simulation)
   - Subsequent calls: <100ms (retrieved from cache)

3. **Test Statistics Caching:**

   ```bash
   curl http://localhost:8080/stats/daily
   ```

   - First call: ~4 seconds (complex calculation simulation)
   - Subsequent calls: <100ms (retrieved from cache)

4. **View Cache Metrics:**
   ```bash
   curl http://localhost:8080/cache/metrics
   ```

### Expected Response Format

```json
{
  "data": {
    "id": 1,
    "name": "User 1",
    "email": "user1@example.com",
    "department": "Engineering"
  },
  "executionTimeMs": 2003,
  "totalServiceCalls": 1,
  "cacheStatus": "Retrieved from database"
}
```

After caching:

```json
{
  "data": {
    "id": 1,
    "name": "User 1",
    "email": "user1@example.com",
    "department": "Engineering"
  },
  "executionTimeMs": 15,
  "totalServiceCalls": 1,
  "cacheStatus": "Retrieved from cache"
}
```

## Cache Configuration

The application configures three cache regions:

### userCache

- **Max Entries**: 100
- **Time to Live**: 10 minutes
- **Time to Idle**: 5 minutes
- **Eviction Policy**: LRU (Least Recently Used)

### productCache

- **Max Entries**: 50
- **Time to Live**: 5 minutes
- **Time to Idle**: 3 minutes
- **Eviction Policy**: LRU

### statisticsCache

- **Max Entries**: 20
- **Time to Live**: 2 minutes
- **Time to Idle**: 1 minute
- **Eviction Policy**: LRU

## Key Components

### 1. Main Application Class

- `@SpringBootApplication` - Spring Boot main class
- `@EnableCaching` - Enables Spring's cache management
- `cacheManager()` bean - Configures Ehcache programmatically

### 2. Service Layer

- `UserService` - Contains `@Cacheable` methods
- Simulates slow operations (database, API calls, calculations)
- Tracks call counts for demonstration

### 3. REST Controller

- `CacheController` - Provides endpoints for testing
- Measures execution time
- Returns cache performance metrics

### 4. Entity Classes

- `User` - User data model
- `Product` - Product data model
- `CacheResponse<T>` - Response wrapper with performance metrics

## Dependencies

The project uses the following key dependencies:

- **Spring Boot Starter Web** - REST API support
- **Spring Boot Starter Cache** - Spring Cache abstraction
- **Ehcache** - Caching implementation
- **Spring Context Support** - Cache integration support
- **Spring Boot Actuator** - Monitoring endpoints

## Monitoring and Debugging

### Console Output

The application provides detailed console logging:

- Cache initialization messages
- Service method call tracking
- Performance indicators

### Example Console Output

```
=== Ehcache Spring Application Started ===
Ehcache initialized with multiple cache regions:
- userCache: 100 entries, 10 min TTL, 5 min idle
- productCache: 50 entries, 5 min TTL, 3 min idle
- statisticsCache: 20 entries, 2 min TTL, 1 min idle

🔍 Fetching user from database (Call #1) - User ID: 1
✅ User retrieved from database: User 1
```

### Cache Metrics Endpoint

Visit `http://localhost:8080/cache/metrics` to see:

- Total service method calls
- Cache configuration details
- Performance tips

## Troubleshooting

### Common Issues

1. **Port 8080 already in use**

   ```bash
   mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
   ```

2. **Java version issues**

   - Ensure Java 11+ is installed
   - Check `JAVA_HOME` environment variable

3. **Maven compilation errors**
   ```bash
   mvn clean install -U
   ```

### Logs Location

- Console output shows cache operations
- Temporary cache files: `java.io.tmpdir/ehcache`

## Performance Benefits

The caching implementation demonstrates significant performance improvements:

- **User queries**: 2000ms → <100ms (95%+ improvement)
- **Product queries**: 3000ms → <100ms (96%+ improvement)
- **Statistics generation**: 4000ms → <100ms (97%+ improvement)

## Best Practices Demonstrated

1. **Java-based Configuration**: Modern approach over XML
2. **Multiple Cache Regions**: Different policies for different data types
3. **Performance Monitoring**: Built-in metrics and timing
4. **Proper Resource Management**: Cache cleanup on shutdown
5. **RESTful Testing**: Easy-to-use endpoints for validation

## Testing

The project includes a comprehensive test suite that verifies all aspects of the caching functionality.

### Test Structure

```
src/test/java/com/example/cache/
├── EhcacheSpringApplicationTest.java    # Application context and configuration tests
├── UserServiceTest.java                 # Service layer caching tests
├── CacheControllerTest.java            # REST endpoint integration tests
└── CacheTestSuite.java                 # Test suite runner
```

### Running Tests

**Run all tests:**

```bash
mvn test
```

**Run specific test class:**

```bash
mvn test -Dtest=UserServiceTest
mvn test -Dtest=CacheControllerTest
mvn test -Dtest=EhcacheSpringApplicationTest
```

**Run test suite:**

```bash
mvn test -Dtest=CacheTestSuite
```

**Run tests with detailed output:**

```bash
mvn test -Dtest=UserServiceTest -Dspring.profiles.active=test -Dlogging.level.com.example.cache=DEBUG
```

### Test Coverage

#### 1. EhcacheSpringApplicationTest

- ✅ Application context loads successfully
- ✅ Cache manager is properly configured
- ✅ All cache regions are created (userCache, productCache, statisticsCache)
- ✅ Cache names are correctly configured

#### 2. UserServiceTest

- ✅ User caching functionality (cache miss → cache hit)
- ✅ Product caching functionality (cache miss → cache hit)
- ✅ Statistics caching functionality (cache miss → cache hit)
- ✅ Different cache keys work independently
- ✅ Performance improvement verification (10x+ improvement)
- ✅ Call counter accuracy
- ✅ Cache eviction behavior

#### 3. CacheControllerTest

- ✅ All REST endpoints return correct JSON structure
- ✅ Cache performance demonstrated through response times
- ✅ Cache status correctly reported ("Retrieved from cache" vs "Retrieved from database")
- ✅ Multiple users cached separately
- ✅ Health and metrics endpoints functionality
- ✅ Error handling for edge cases

### Test Results Example

When you run the tests, you'll see output like:

```
Cache Miss Duration: 2003ms
Cache Hit Duration: 15ms
Performance Improvement: 133.5x

First call (cache miss): 2001ms
Second call (cache hit): 12ms
Performance improvement: 166.8x
```

### Test Assertions

The tests verify:

- **Performance**: Cache hits are <100ms, cache misses are >1500ms
- **Data Integrity**: Cached data matches original data exactly
- **Cache Behavior**: Subsequent calls with same parameters hit cache
- **Isolation**: Different cache keys don't interfere with each other
- **Configuration**: All cache regions are properly configured
- **REST API**: All endpoints return correct HTTP status and JSON structure

### Continuous Integration

To run tests in CI/CD pipeline:

```bash
# Basic test run
mvn clean test

# With coverage report
mvn clean test jacoco:report

# Integration tests only
mvn clean test -Dtest="*Test"

# Performance tests with timing
mvn clean test -Dtest="*Test" -Dspring.profiles.active=performance
```

## Next Steps

To extend this demo:

1. Add cache eviction endpoints (`@CacheEvict`)
2. Implement cache update operations (`@CachePut`)
3. Add database integration (JPA/Hibernate)
4. Configure distributed caching
5. Add cache statistics monitoring with Micrometer
6. Implement cache warming strategies
7. Add cache metrics with Micrometer and Prometheus
8. Configure cache clustering for high availability

## License

This project is for educational purposes demonstrating Ehcache integration with Spring Boot.
