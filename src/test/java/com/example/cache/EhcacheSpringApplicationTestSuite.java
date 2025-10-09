package com.example.cache;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Comprehensive test suite for EhcacheSpringApplication
 * Contains all tests for application startup, caching functionality, controllers, services, and entities
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DisplayName("EhcacheSpringApplication Complete Test Suite")
class EhcacheSpringApplicationTestSuite {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private UserService userService;

    private String baseUrl;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port;
        clearAllCaches();
    }

    // ========================================
    // APPLICATION STARTUP AND CONFIGURATION TESTS
    // ========================================

    @Nested
    @DisplayName("Application Startup Tests")
    class ApplicationStartupTests {

        @Test
        @DisplayName("Should load application context successfully")
        void contextLoads() {
            assertNotNull(applicationContext, "Application context should not be null");
        }

        @Test
        @DisplayName("Should configure cache manager bean")
        void shouldConfigureCacheManager() {
            assertNotNull(cacheManager, "Cache manager should not be null");
            assertEquals("org.springframework.cache.ehcache.EhCacheCacheManager", 
                        cacheManager.getClass().getName(),
                        "Should be EhCache cache manager");
        }

        @Test
        @DisplayName("Should configure all required cache regions")
        void shouldConfigureAllCacheRegions() {
            // Verify all expected caches are configured
            assertNotNull(cacheManager.getCache("userCache"), "userCache should be configured");
            assertNotNull(cacheManager.getCache("productCache"), "productCache should be configured");
            assertNotNull(cacheManager.getCache("statisticsCache"), "statisticsCache should be configured");
        }

        @Test
        @DisplayName("Should have UserService bean configured")
        void shouldHaveUserServiceBean() {
            UserService userService = applicationContext.getBean(UserService.class);
            assertNotNull(userService, "UserService bean should be available");
        }

        @Test
        @DisplayName("Should have CacheController bean configured")
        void shouldHaveCacheControllerBean() {
            CacheController cacheController = applicationContext.getBean(CacheController.class);
            assertNotNull(cacheController, "CacheController bean should be available");
        }

        @Test
        @DisplayName("Should enable caching annotation support")
        void shouldEnableCachingAnnotationSupport() {
            // Verify that caching is enabled by checking if cache manager is available
            assertTrue(applicationContext.containsBean("cacheManager"), 
                      "Cache manager bean should be present when caching is enabled");
        }
    }

    // ========================================
    // USER SERVICE CACHING TESTS
    // ========================================

    @Nested
    @DisplayName("User Service Caching Tests")
    class UserServiceCachingTests {

        @Test
        @DisplayName("Should cache user data on first call")
        void shouldCacheUserDataOnFirstCall() {
            Long userId = 1L;
            
            // First call - should hit the service method
            User user1 = userService.getUserById(userId);
            
            // Verify user data
            assertNotNull(user1, "User should not be null");
            assertEquals(userId, user1.getId(), "User ID should match");
            assertEquals("User 1", user1.getName(), "User name should be correct");
            assertEquals("user1@example.com", user1.getEmail(), "User email should be correct");
            assertEquals("Engineering", user1.getDepartment(), "User department should be correct");
            
            // Verify data is cached
            Cache userCache = cacheManager.getCache("userCache");
            assertNotNull(userCache, "User cache should exist");
            assertNotNull(userCache.get(userId), "User should be cached");
        }

        @Test
        @DisplayName("Should return cached user data on subsequent calls")
        void shouldReturnCachedUserDataOnSubsequentCalls() {
            Long userId = 2L;
            
            // First call
            User user1 = userService.getUserById(userId);
            int callCountAfterFirst = userService.getUserCallCount();
            
            // Second call - should return cached data
            User user2 = userService.getUserById(userId);
            int callCountAfterSecond = userService.getUserCallCount();
            
            // Verify same object returned and no additional service calls
            assertEquals(user1.getId(), user2.getId(), "Users should have same ID");
            assertEquals(user1.getName(), user2.getName(), "Users should have same name");
            assertEquals(callCountAfterFirst, callCountAfterSecond, "Service method should not be called again");
        }

        @Test
        @DisplayName("Should handle multiple different user IDs")
        void shouldHandleMultipleDifferentUserIds() {
            // Call service with different user IDs
            User user1 = userService.getUserById(1L);
            User user2 = userService.getUserById(2L);
            User user3 = userService.getUserById(3L);
            
            // Verify all users are different
            assertNotEquals(user1.getId(), user2.getId(), "Users should have different IDs");
            assertNotEquals(user2.getId(), user3.getId(), "Users should have different IDs");
            assertNotEquals(user1.getName(), user2.getName(), "Users should have different names");
            
            // Verify all are cached
            Cache userCache = cacheManager.getCache("userCache");
            assertNotNull(userCache.get(1L), "User 1 should be cached");
            assertNotNull(userCache.get(2L), "User 2 should be cached");
            assertNotNull(userCache.get(3L), "User 3 should be cached");
        }

        @Test
        @DisplayName("Should track user service call count correctly")
        void shouldTrackUserServiceCallCountCorrectly() {
            int initialCount = userService.getUserCallCount();
            
            // Make multiple calls with same ID (should only increment once due to caching)
            userService.getUserById(1L);
            userService.getUserById(1L);
            userService.getUserById(1L);
            
            assertEquals(initialCount + 1, userService.getUserCallCount(), 
                        "Call count should increment only once due to caching");
        }
    }

    @Nested
    @DisplayName("Product Service Caching Tests")
    class ProductServiceCachingTests {

        @Test
        @DisplayName("Should cache product data on first call")
        void shouldCacheProductDataOnFirstCall() {
            String productName = "laptop";
            
            // First call
            Product product = userService.getProductByName(productName);
            
            // Verify product data
            assertNotNull(product, "Product should not be null");
            assertEquals(productName, product.getName(), "Product name should match");
            assertEquals(999.99, product.getPrice(), "Product price should be correct");
            assertEquals("Electronics", product.getCategory(), "Product category should be correct");
            assertTrue(product.getInStock(), "Product should be in stock");
            
            // Verify data is cached
            Cache productCache = cacheManager.getCache("productCache");
            assertNotNull(productCache, "Product cache should exist");
            assertNotNull(productCache.get(productName), "Product should be cached");
        }

        @Test
        @DisplayName("Should return cached product data on subsequent calls")
        void shouldReturnCachedProductDataOnSubsequentCalls() {
            String productName = "smartphone";
            
            // First call
            Product product1 = userService.getProductByName(productName);
            int callCountAfterFirst = userService.getProductCallCount();
            
            // Second call - should return cached data
            Product product2 = userService.getProductByName(productName);
            int callCountAfterSecond = userService.getProductCallCount();
            
            // Verify same data returned and no additional service calls
            assertEquals(product1.getName(), product2.getName(), "Products should have same name");
            assertEquals(product1.getPrice(), product2.getPrice(), "Products should have same price");
            assertEquals(callCountAfterFirst, callCountAfterSecond, "Service method should not be called again");
        }

        @Test
        @DisplayName("Should track product service call count correctly")
        void shouldTrackProductServiceCallCountCorrectly() {
            int initialCount = userService.getProductCallCount();
            
            // Make multiple calls with same product name
            userService.getProductByName("tablet");
            userService.getProductByName("tablet");
            
            assertEquals(initialCount + 1, userService.getProductCallCount(), 
                        "Call count should increment only once due to caching");
        }
    }

    @Nested
    @DisplayName("Statistics Service Caching Tests")
    class StatisticsServiceCachingTests {

        @Test
        @DisplayName("Should cache statistics data on first call")
        void shouldCacheStatisticsDataOnFirstCall() {
            String reportType = "daily";
            
            // First call
            String statistics = userService.generateStatistics(reportType);
            
            // Verify statistics data
            assertNotNull(statistics, "Statistics should not be null");
            assertTrue(statistics.contains("Statistics Report: " + reportType), "Should contain report type");
            assertTrue(statistics.contains("Total Users: 1,234"), "Should contain user count");
            assertTrue(statistics.contains("Revenue: $12,345"), "Should contain revenue");
            
            // Verify data is cached
            Cache statisticsCache = cacheManager.getCache("statisticsCache");
            assertNotNull(statisticsCache, "Statistics cache should exist");
            assertNotNull(statisticsCache.get(reportType), "Statistics should be cached");
        }

        @Test
        @DisplayName("Should return cached statistics on subsequent calls")
        void shouldReturnCachedStatisticsOnSubsequentCalls() {
            String reportType = "weekly";
            
            // First call
            String stats1 = userService.generateStatistics(reportType);
            int callCountAfterFirst = userService.getStatisticsCallCount();
            
            // Second call - should return cached data
            String stats2 = userService.generateStatistics(reportType);
            int callCountAfterSecond = userService.getStatisticsCallCount();
            
            // Verify same data returned and no additional service calls
            assertEquals(stats1, stats2, "Statistics should be identical");
            assertEquals(callCountAfterFirst, callCountAfterSecond, "Service method should not be called again");
        }

        @Test
        @DisplayName("Should track statistics service call count correctly")
        void shouldTrackStatisticsServiceCallCountCorrectly() {
            int initialCount = userService.getStatisticsCallCount();
            
            // Make multiple calls with same report type
            userService.generateStatistics("monthly");
            userService.generateStatistics("monthly");
            
            assertEquals(initialCount + 1, userService.getStatisticsCallCount(), 
                        "Call count should increment only once due to caching");
        }
    }

    // ========================================
    // PERFORMANCE TESTS
    // ========================================

    @Nested
    @DisplayName("Performance Tests")
    class PerformanceTests {

        @Test
        @DisplayName("Should demonstrate performance improvement with caching")
        void shouldDemonstratePerformanceImprovementWithCaching() {
            Long userId = 100L;
            
            // First call - should be slow (hits service method)
            long startTime1 = System.currentTimeMillis();
            userService.getUserById(userId);
            long duration1 = System.currentTimeMillis() - startTime1;
            
            // Second call - should be fast (from cache)
            long startTime2 = System.currentTimeMillis();
            userService.getUserById(userId);
            long duration2 = System.currentTimeMillis() - startTime2;
            
            // Cache hit should be significantly faster
            assertTrue(duration1 > 1000, "First call should take more than 1 second");
            assertTrue(duration2 < 100, "Second call should take less than 100ms");
        }
    }

    // ========================================
    // REST CONTROLLER ENDPOINT TESTS
    // ========================================

    @Nested
    @DisplayName("User Endpoint Tests")
    class UserEndpointTests {

        @Test
        @DisplayName("Should return user data with cache response wrapper")
        void shouldReturnUserDataWithCacheResponseWrapper() {
            // Make request to user endpoint
            ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl + "/user/1", String.class);

            // Verify response
            assertEquals(HttpStatus.OK, response.getStatusCode(), "Should return 200 OK");
            assertNotNull(response.getBody(), "Response body should not be null");
            
            String responseBody = response.getBody();
            assertTrue(responseBody.contains("\"id\":1"), "Should contain user ID");
            assertTrue(responseBody.contains("\"name\":\"User 1\""), "Should contain user name");
            assertTrue(responseBody.contains("\"email\":\"user1@example.com\""), "Should contain user email");
            assertTrue(responseBody.contains("\"executionTimeMs\""), "Should contain execution time");
            assertTrue(responseBody.contains("\"totalServiceCalls\""), "Should contain service call count");
            assertTrue(responseBody.contains("\"cacheStatus\""), "Should contain cache status");
        }

        @Test
        @DisplayName("Should demonstrate caching performance improvement")
        void shouldDemonstrateCachingPerformanceImprovement() {
            // First call - should be slow (from database)
            long startTime1 = System.currentTimeMillis();
            ResponseEntity<String> response1 = restTemplate.getForEntity(
                baseUrl + "/user/2", String.class);
            long duration1 = System.currentTimeMillis() - startTime1;

            // Second call - should be fast (from cache)
            long startTime2 = System.currentTimeMillis();
            ResponseEntity<String> response2 = restTemplate.getForEntity(
                baseUrl + "/user/2", String.class);
            long duration2 = System.currentTimeMillis() - startTime2;

            // Verify both calls succeeded
            assertEquals(HttpStatus.OK, response1.getStatusCode(), "First call should succeed");
            assertEquals(HttpStatus.OK, response2.getStatusCode(), "Second call should succeed");

            // Second call should be significantly faster
            assertTrue(duration1 > duration2, "Second call should be faster due to caching");
        }

        @Test
        @DisplayName("Should handle different user IDs correctly")
        void shouldHandleDifferentUserIdsCorrectly() {
            // Test multiple user IDs
            ResponseEntity<String> response1 = restTemplate.getForEntity(
                baseUrl + "/user/10", String.class);
            ResponseEntity<String> response2 = restTemplate.getForEntity(
                baseUrl + "/user/20", String.class);

            // Verify both responses are successful
            assertEquals(HttpStatus.OK, response1.getStatusCode(), "User 10 request should succeed");
            assertEquals(HttpStatus.OK, response2.getStatusCode(), "User 20 request should succeed");

            // Verify different user data
            assertTrue(response1.getBody().contains("\"id\":10"), "Should contain user ID 10");
            assertTrue(response2.getBody().contains("\"id\":20"), "Should contain user ID 20");
            assertTrue(response1.getBody().contains("\"name\":\"User 10\""), "Should contain user name 10");
            assertTrue(response2.getBody().contains("\"name\":\"User 20\""), "Should contain user name 20");
        }
    }

    @Nested
    @DisplayName("Product Endpoint Tests")
    class ProductEndpointTests {

        @Test
        @DisplayName("Should return product data with cache response wrapper")
        void shouldReturnProductDataWithCacheResponseWrapper() {
            // Make request to product endpoint
            ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl + "/product/laptop", String.class);

            // Verify response
            assertEquals(HttpStatus.OK, response.getStatusCode(), "Should return 200 OK");
            assertNotNull(response.getBody(), "Response body should not be null");
            
            String responseBody = response.getBody();
            assertTrue(responseBody.contains("\"name\":\"laptop\""), "Should contain product name");
            assertTrue(responseBody.contains("\"price\":999.99"), "Should contain product price");
            assertTrue(responseBody.contains("\"category\":\"Electronics\""), "Should contain product category");
            assertTrue(responseBody.contains("\"inStock\":true"), "Should contain stock status");
            assertTrue(responseBody.contains("\"executionTimeMs\""), "Should contain execution time");
        }

        @Test
        @DisplayName("Should cache product data correctly")
        void shouldCacheProductDataCorrectly() {
            String productName = "smartphone";
            
            // First call
            ResponseEntity<String> response1 = restTemplate.getForEntity(
                baseUrl + "/product/" + productName, String.class);
            
            // Second call
            ResponseEntity<String> response2 = restTemplate.getForEntity(
                baseUrl + "/product/" + productName, String.class);

            // Both calls should succeed
            assertEquals(HttpStatus.OK, response1.getStatusCode(), "First call should succeed");
            assertEquals(HttpStatus.OK, response2.getStatusCode(), "Second call should succeed");

            // Verify product is cached
            Cache productCache = cacheManager.getCache("productCache");
            assertNotNull(productCache, "Product cache should exist");
            assertNotNull(productCache.get(productName), "Product should be cached");
        }
    }

    @Nested
    @DisplayName("Statistics Endpoint Tests")
    class StatisticsEndpointTests {

        @Test
        @DisplayName("Should return statistics data with cache response wrapper")
        void shouldReturnStatisticsDataWithCacheResponseWrapper() {
            // Make request to statistics endpoint
            ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl + "/stats/daily", String.class);

            // Verify response
            assertEquals(HttpStatus.OK, response.getStatusCode(), "Should return 200 OK");
            assertNotNull(response.getBody(), "Response body should not be null");
            
            String responseBody = response.getBody();
            assertTrue(responseBody.contains("Statistics Report: daily"), "Should contain report type");
            assertTrue(responseBody.contains("Total Users: 1,234"), "Should contain user count");
            assertTrue(responseBody.contains("Revenue: $12,345"), "Should contain revenue");
            assertTrue(responseBody.contains("\"executionTimeMs\""), "Should contain execution time");
        }

        @Test
        @DisplayName("Should handle different report types")
        void shouldHandleDifferentReportTypes() {
            // Test different report types
            ResponseEntity<String> dailyResponse = restTemplate.getForEntity(
                baseUrl + "/stats/daily", String.class);
            ResponseEntity<String> weeklyResponse = restTemplate.getForEntity(
                baseUrl + "/stats/weekly", String.class);

            // Verify both responses are successful
            assertEquals(HttpStatus.OK, dailyResponse.getStatusCode(), "Daily stats should succeed");
            assertEquals(HttpStatus.OK, weeklyResponse.getStatusCode(), "Weekly stats should succeed");

            // Verify different report types in response
            assertTrue(dailyResponse.getBody().contains("Statistics Report: daily"), 
                      "Should contain daily report");
            assertTrue(weeklyResponse.getBody().contains("Statistics Report: weekly"), 
                      "Should contain weekly report");
        }
    }

    @Nested
    @DisplayName("Utility Endpoint Tests")
    class UtilityEndpointTests {

        @Test
        @DisplayName("Should return cache metrics information")
        void shouldReturnCacheMetricsInformation() {
            // Make some cached calls first to generate metrics
            restTemplate.getForEntity(baseUrl + "/user/1", String.class);
            restTemplate.getForEntity(baseUrl + "/product/tablet", String.class);

            // Get cache metrics
            ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl + "/cache/metrics", String.class);

            // Verify response
            assertEquals(HttpStatus.OK, response.getStatusCode(), "Should return 200 OK");
            assertNotNull(response.getBody(), "Response body should not be null");
            
            String responseBody = response.getBody();
            assertTrue(responseBody.contains("Cache Performance Metrics"), "Should contain metrics header");
            assertTrue(responseBody.contains("User Service Calls"), "Should contain user service calls");
            assertTrue(responseBody.contains("Product Service Calls"), "Should contain product service calls");
            assertTrue(responseBody.contains("Statistics Service Calls"), "Should contain statistics service calls");
            assertTrue(responseBody.contains("Cache Configuration"), "Should contain cache configuration");
        }

        @Test
        @DisplayName("Should return health check information")
        void shouldReturnHealthCheckInformation() {
            // Make request to health endpoint
            ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl + "/health", String.class);

            // Verify response
            assertEquals(HttpStatus.OK, response.getStatusCode(), "Should return 200 OK");
            assertNotNull(response.getBody(), "Response body should not be null");
            
            String responseBody = response.getBody();
            assertTrue(responseBody.contains("Ehcache Spring Application is running"), 
                      "Should contain running status");
            assertTrue(responseBody.contains("Try these endpoints"), "Should contain endpoint information");
            assertTrue(responseBody.contains("GET /user/{id}"), "Should contain user endpoint");
            assertTrue(responseBody.contains("GET /product/{name}"), "Should contain product endpoint");
            assertTrue(responseBody.contains("GET /stats/{reportType}"), "Should contain stats endpoint");
        }
    }

    // ========================================
    // ENTITY TESTS
    // ========================================

    @Nested
    @DisplayName("User Entity Tests")
    class UserEntityTests {

        @Test
        @DisplayName("Should create User with default constructor")
        void shouldCreateUserWithDefaultConstructor() {
            User user = new User();
            
            assertNotNull(user, "User should not be null");
            assertNull(user.getId(), "ID should be null by default");
            assertNull(user.getName(), "Name should be null by default");
            assertNull(user.getEmail(), "Email should be null by default");
            assertNull(user.getDepartment(), "Department should be null by default");
        }

        @Test
        @DisplayName("Should create User with parameterized constructor")
        void shouldCreateUserWithParameterizedConstructor() {
            Long id = 1L;
            String name = "John Doe";
            String email = "john.doe@example.com";
            String department = "Engineering";
            
            User user = new User(id, name, email, department);
            
            assertNotNull(user, "User should not be null");
            assertEquals(id, user.getId(), "ID should match constructor parameter");
            assertEquals(name, user.getName(), "Name should match constructor parameter");
            assertEquals(email, user.getEmail(), "Email should match constructor parameter");
            assertEquals(department, user.getDepartment(), "Department should match constructor parameter");
        }

        @Test
        @DisplayName("Should set and get User properties correctly")
        void shouldSetAndGetUserPropertiesCorrectly() {
            User user = new User();
            Long id = 2L;
            String name = "Jane Smith";
            String email = "jane.smith@example.com";
            String department = "Marketing";
            
            // Set properties
            user.setId(id);
            user.setName(name);
            user.setEmail(email);
            user.setDepartment(department);
            
            // Verify properties
            assertEquals(id, user.getId(), "ID should be set correctly");
            assertEquals(name, user.getName(), "Name should be set correctly");
            assertEquals(email, user.getEmail(), "Email should be set correctly");
            assertEquals(department, user.getDepartment(), "Department should be set correctly");
        }

        @Test
        @DisplayName("Should generate correct toString representation")
        void shouldGenerateCorrectToStringRepresentation() {
            User user = new User(3L, "Bob Wilson", "bob.wilson@example.com", "Sales");
            
            String toString = user.toString();
            
            assertNotNull(toString, "toString should not be null");
            assertTrue(toString.contains("User{"), "toString should start with User{");
            assertTrue(toString.contains("id=3"), "toString should contain ID");
            assertTrue(toString.contains("name='Bob Wilson'"), "toString should contain name");
            assertTrue(toString.contains("email='bob.wilson@example.com'"), "toString should contain email");
            assertTrue(toString.contains("department='Sales'"), "toString should contain department");
        }
    }

    @Nested
    @DisplayName("Product Entity Tests")
    class ProductEntityTests {

        @Test
        @DisplayName("Should create Product with default constructor")
        void shouldCreateProductWithDefaultConstructor() {
            Product product = new Product();
            
            assertNotNull(product, "Product should not be null");
            assertNull(product.getName(), "Name should be null by default");
            assertNull(product.getPrice(), "Price should be null by default");
            assertNull(product.getCategory(), "Category should be null by default");
            assertNull(product.getInStock(), "InStock should be null by default");
        }

        @Test
        @DisplayName("Should create Product with parameterized constructor")
        void shouldCreateProductWithParameterizedConstructor() {
            String name = "Laptop";
            Double price = 999.99;
            String category = "Electronics";
            Boolean inStock = true;
            
            Product product = new Product(name, price, category, inStock);
            
            assertNotNull(product, "Product should not be null");
            assertEquals(name, product.getName(), "Name should match constructor parameter");
            assertEquals(price, product.getPrice(), "Price should match constructor parameter");
            assertEquals(category, product.getCategory(), "Category should match constructor parameter");
            assertEquals(inStock, product.getInStock(), "InStock should match constructor parameter");
        }

        @Test
        @DisplayName("Should set and get Product properties correctly")
        void shouldSetAndGetProductPropertiesCorrectly() {
            Product product = new Product();
            String name = "Smartphone";
            Double price = 599.99;
            String category = "Mobile";
            Boolean inStock = false;
            
            // Set properties
            product.setName(name);
            product.setPrice(price);
            product.setCategory(category);
            product.setInStock(inStock);
            
            // Verify properties
            assertEquals(name, product.getName(), "Name should be set correctly");
            assertEquals(price, product.getPrice(), "Price should be set correctly");
            assertEquals(category, product.getCategory(), "Category should be set correctly");
            assertEquals(inStock, product.getInStock(), "InStock should be set correctly");
        }

        @Test
        @DisplayName("Should generate correct toString representation")
        void shouldGenerateCorrectToStringRepresentation() {
            Product product = new Product("Tablet", 299.99, "Electronics", true);
            
            String toString = product.toString();
            
            assertNotNull(toString, "toString should not be null");
            assertTrue(toString.contains("Product{"), "toString should start with Product{");
            assertTrue(toString.contains("name='Tablet'"), "toString should contain name");
            assertTrue(toString.contains("price=299.99"), "toString should contain price");
            assertTrue(toString.contains("category='Electronics'"), "toString should contain category");
            assertTrue(toString.contains("inStock=true"), "toString should contain inStock");
        }
    }

    @Nested
    @DisplayName("CacheResponse Entity Tests")
    class CacheResponseEntityTests {

        @Test
        @DisplayName("Should create CacheResponse with all parameters")
        void shouldCreateCacheResponseWithAllParameters() {
            User userData = new User(1L, "Test User", "test@example.com", "IT");
            long executionTime = 150L;
            int totalCalls = 5;
            String cacheStatus = "Retrieved from cache";
            
            CacheResponse<User> response = new CacheResponse<>(userData, executionTime, totalCalls, cacheStatus);
            
            assertNotNull(response, "CacheResponse should not be null");
            assertEquals(userData, response.getData(), "Data should match constructor parameter");
            assertEquals(executionTime, response.getExecutionTimeMs(), "Execution time should match");
            assertEquals(totalCalls, response.getTotalServiceCalls(), "Total calls should match");
            assertEquals(cacheStatus, response.getCacheStatus(), "Cache status should match");
        }

        @Test
        @DisplayName("Should work with different data types")
        void shouldWorkWithDifferentDataTypes() {
            // Test with String data
            String stringData = "Test String";
            CacheResponse<String> stringResponse = new CacheResponse<>(stringData, 100L, 1, "Fresh data");
            assertEquals(stringData, stringResponse.getData(), "Should handle String data");
            
            // Test with Product data
            Product productData = new Product("Test Product", 99.99, "Test Category", true);
            CacheResponse<Product> productResponse = new CacheResponse<>(productData, 200L, 2, "Cached data");
            assertEquals(productData, productResponse.getData(), "Should handle Product data");
            
            // Test with Integer data
            Integer integerData = 42;
            CacheResponse<Integer> integerResponse = new CacheResponse<>(integerData, 50L, 3, "Generated");
            assertEquals(integerData, integerResponse.getData(), "Should handle Integer data");
        }
    }

    // ========================================
    // INTEGRATION TESTS
    // ========================================

    @Nested
    @DisplayName("Cache Integration Tests")
    class CacheIntegrationTests {

        @Test
        @DisplayName("Should populate all cache regions through endpoints")
        void shouldPopulateAllCacheRegionsThroughEndpoints() {
            // Make calls to populate all caches
            restTemplate.getForEntity(baseUrl + "/user/1", String.class);
            restTemplate.getForEntity(baseUrl + "/product/laptop", String.class);
            restTemplate.getForEntity(baseUrl + "/stats/daily", String.class);

            // Verify all caches have data
            Cache userCache = cacheManager.getCache("userCache");
            Cache productCache = cacheManager.getCache("productCache");
            Cache statisticsCache = cacheManager.getCache("statisticsCache");

            assertNotNull(userCache.get(1L), "User cache should contain data");
            assertNotNull(productCache.get("laptop"), "Product cache should contain data");
            assertNotNull(statisticsCache.get("daily"), "Statistics cache should contain data");
        }

        @Test
        @DisplayName("Should demonstrate cache isolation between different keys")
        void shouldDemonstrateCacheIsolationBetweenDifferentKeys() {
            // Populate caches with different keys
            restTemplate.getForEntity(baseUrl + "/user/1", String.class);
            restTemplate.getForEntity(baseUrl + "/user/2", String.class);
            restTemplate.getForEntity(baseUrl + "/product/laptop", String.class);
            restTemplate.getForEntity(baseUrl + "/product/phone", String.class);

            // Verify cache isolation
            Cache userCache = cacheManager.getCache("userCache");
            Cache productCache = cacheManager.getCache("productCache");

            assertNotNull(userCache.get(1L), "User 1 should be cached");
            assertNotNull(userCache.get(2L), "User 2 should be cached");
            assertNotNull(productCache.get("laptop"), "Laptop should be cached");
            assertNotNull(productCache.get("phone"), "Phone should be cached");
        }
    }

    /**
     * Helper method to clear all caches
     */
    private void clearAllCaches() {
        cacheManager.getCacheNames().forEach(cacheName -> {
            Cache cache = cacheManager.getCache(cacheName);
            if (cache != null) {
                cache.clear();
            }
        });
    }
}
