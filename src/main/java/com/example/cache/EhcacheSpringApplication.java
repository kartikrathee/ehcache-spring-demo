package com.example.cache;

import net.sf.ehcache.CacheManager;
import net.sf.ehcache.config.CacheConfiguration;
import net.sf.ehcache.config.Configuration;
import net.sf.ehcache.config.DiskStoreConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.ehcache.EhCacheCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Complete Spring Boot application demonstrating Ehcache integration
 * 
 * This application showcases:
 * 1. Ehcache configuration using Java-based configuration
 * 2. Spring Cache abstraction with @EnableCaching
 * 3. Service method caching with @Cacheable annotation
 * 4. Performance demonstration through simulated slow operations
 * 
 * To run this application:
 * 1. mvn clean compile
 * 2. mvn spring-boot:run
 * 3. Visit http://localhost:8080/user/1 to test caching
 * 4. Visit http://localhost:8080/product/laptop to test product caching
 * 5. Call the same endpoint multiple times to see caching in action!
 */
@SpringBootApplication
@EnableCaching
public class EhcacheSpringApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(EhcacheSpringApplication.class, args);
        
        // Demonstration of caching functionality
        System.out.println("\n=== Ehcache Spring Application Started ===");
        System.out.println("Visit: http://localhost:8080/user/1 to test caching");
        System.out.println("Visit: http://localhost:8080/product/laptop to test product caching");
        System.out.println("Visit: http://localhost:8080/stats/daily to test statistics caching");
        System.out.println("Visit: http://localhost:8080/cache/metrics to view cache metrics");
        System.out.println("Call the same endpoint multiple times to see caching in action!");
    }
    
    /**
     * Configure Ehcache programmatically using Java configuration
     * This replaces the traditional ehcache.xml approach
     */
    @Bean
    public org.springframework.cache.CacheManager cacheManager() {
        // Create Ehcache configuration programmatically
        Configuration config = new Configuration();
        
        // Configure disk store
        DiskStoreConfiguration diskStoreConfiguration = new DiskStoreConfiguration();
        diskStoreConfiguration.setPath("java.io.tmpdir/ehcache");
        config.addDiskStore(diskStoreConfiguration);
        
        // User cache configuration
        CacheConfiguration userCacheConfig = new CacheConfiguration();
        userCacheConfig.setName("userCache");
        userCacheConfig.setMaxEntriesLocalHeap(100);
        userCacheConfig.setTimeToLiveSeconds(600); // 10 minutes
        userCacheConfig.setTimeToIdleSeconds(300); // 5 minutes idle
        userCacheConfig.setMemoryStoreEvictionPolicy("LRU");
        config.addCache(userCacheConfig);
        
        // Product cache configuration
        CacheConfiguration productCacheConfig = new CacheConfiguration();
        productCacheConfig.setName("productCache");
        productCacheConfig.setMaxEntriesLocalHeap(50);
        productCacheConfig.setTimeToLiveSeconds(300); // 5 minutes
        productCacheConfig.setTimeToIdleSeconds(180); // 3 minutes idle
        productCacheConfig.setMemoryStoreEvictionPolicy("LRU");
        config.addCache(productCacheConfig);
        
        // Statistics cache configuration
        CacheConfiguration statsCacheConfig = new CacheConfiguration();
        statsCacheConfig.setName("statisticsCache");
        statsCacheConfig.setMaxEntriesLocalHeap(20);
        statsCacheConfig.setTimeToLiveSeconds(120); // 2 minutes
        statsCacheConfig.setTimeToIdleSeconds(60); // 1 minute idle
        statsCacheConfig.setMemoryStoreEvictionPolicy("LRU");
        config.addCache(statsCacheConfig);
        
        // Create and configure cache manager
        CacheManager ehCacheManager = CacheManager.create(config);
        
        System.out.println("Ehcache initialized with multiple cache regions:");
        System.out.println("- userCache: 100 entries, 10 min TTL, 5 min idle");
        System.out.println("- productCache: 50 entries, 5 min TTL, 3 min idle");
        System.out.println("- statisticsCache: 20 entries, 2 min TTL, 1 min idle");
        
        return new EhCacheCacheManager(ehCacheManager);
    }
}

/**
 * Service class demonstrating various caching scenarios
 */
@Service
class UserService {
    
    private static int userCallCount = 0;
    private static int productCallCount = 0;
    private static int statisticsCallCount = 0;
    
    /**
     * Cacheable method that simulates slow user data retrieval
     * Results are cached in 'userCache' with the user ID as the key
     */
    @Cacheable(value = "userCache", key = "#userId")
    public User getUserById(Long userId) {
        userCallCount++;
        System.out.println("🔍 Fetching user from database (Call #" + userCallCount + ") - User ID: " + userId);
        
        // Simulate slow database operation
        simulateSlowOperation(2000);
        
        // Create and return user object
        User user = new User();
        user.setId(userId);
        user.setName("User " + userId);
        user.setEmail("user" + userId + "@example.com");
        user.setDepartment("Engineering");
        
        System.out.println("✅ User retrieved from database: " + user.getName());
        return user;
    }
    
    /**
     * Cacheable method for product information
     * Demonstrates caching with String keys
     */
    @Cacheable(value = "productCache", key = "#productName")
    public Product getProductByName(String productName) {
        productCallCount++;
        System.out.println("🔍 Fetching product from database (Call #" + productCallCount + ") - Product: " + productName);
        
        // Simulate slow external API call
        simulateSlowOperation(3000);
        
        Product product = new Product();
        product.setName(productName);
        product.setPrice(999.99);
        product.setCategory("Electronics");
        product.setInStock(true);
        
        System.out.println("✅ Product retrieved: " + product.getName() + " - $" + product.getPrice());
        return product;
    }
    
    /**
     * Method that generates complex statistics - perfect for caching
     */
    @Cacheable(value = "statisticsCache", key = "#reportType")
    public String generateStatistics(String reportType) {
        statisticsCallCount++;
        System.out.println("📊 Generating " + reportType + " statistics (Call #" + statisticsCallCount + ")");
        
        // Simulate complex calculation
        simulateSlowOperation(4000);
        
        String statistics = "Statistics Report: " + reportType + 
                          "\nGenerated at: " + java.time.LocalDateTime.now() +
                          "\nTotal Users: 1,234\nActive Sessions: 567\nRevenue: $12,345";
        
        System.out.println("✅ Statistics generated for: " + reportType);
        return statistics;
    }
    
    /**
     * Utility method to simulate slow operations
     */
    private void simulateSlowOperation(int milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
    
    // Methods to get call counts for demonstration
    public int getUserCallCount() { return userCallCount; }
    public int getProductCallCount() { return productCallCount; }
    public int getStatisticsCallCount() { return statisticsCallCount; }
}

/**
 * REST Controller to demonstrate caching functionality
 */
@RestController
class CacheController {
    
    private final UserService userService;
    
    public CacheController(UserService userService) {
        this.userService = userService;
    }
    
    /**
     * Endpoint to test user caching
     * Call this multiple times with the same ID to see caching in action
     */
    @GetMapping("/user/{id}")
    public CacheResponse<User> getUser(@PathVariable Long id) {
        long startTime = System.currentTimeMillis();
        
        User user = userService.getUserById(id);
        
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        return new CacheResponse<>(
            user, 
            executionTime, 
            userService.getUserCallCount(),
            executionTime < 100 ? "Retrieved from cache" : "Retrieved from database"
        );
    }
    
    /**
     * Endpoint to test product caching
     */
    @GetMapping("/product/{name}")
    public CacheResponse<Product> getProduct(@PathVariable String name) {
        long startTime = System.currentTimeMillis();
        
        Product product = userService.getProductByName(name);
        
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        return new CacheResponse<>(
            product, 
            executionTime, 
            userService.getProductCallCount(),
            executionTime < 100 ? "Retrieved from cache" : "Retrieved from database"
        );
    }
    
    /**
     * Endpoint to test statistics caching
     */
    @GetMapping("/stats/{reportType}")
    public CacheResponse<String> getStatistics(@PathVariable String reportType) {
        long startTime = System.currentTimeMillis();
        
        String stats = userService.generateStatistics(reportType);
        
        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;
        
        return new CacheResponse<>(
            stats, 
            executionTime, 
            userService.getStatisticsCallCount(),
            executionTime < 100 ? "Retrieved from cache" : "Generated fresh"
        );
    }
    
    /**
     * Endpoint to show cache performance metrics
     */
    @GetMapping("/cache/metrics")
    public String getCacheMetrics() {
        return "Cache Performance Metrics:\n" +
               "User Service Calls: " + userService.getUserCallCount() + "\n" +
               "Product Service Calls: " + userService.getProductCallCount() + "\n" +
               "Statistics Service Calls: " + userService.getStatisticsCallCount() + "\n\n" +
               "💡 Tip: Call the same endpoint multiple times to see caching benefits!\n" +
               "📊 Cache Configuration:\n" +
               "- userCache: 100 entries, 10 min TTL, 5 min idle\n" +
               "- productCache: 50 entries, 5 min TTL, 3 min idle\n" +
               "- statisticsCache: 20 entries, 2 min TTL, 1 min idle";
    }
    
    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public String health() {
        return "Ehcache Spring Application is running! 🚀\n" +
               "Try these endpoints:\n" +
               "- GET /user/{id} - Test user caching\n" +
               "- GET /product/{name} - Test product caching\n" +
               "- GET /stats/{reportType} - Test statistics caching\n" +
               "- GET /cache/metrics - View cache metrics";
    }
}

/**
 * User entity class
 */
class User {
    private Long id;
    private String name;
    private String email;
    private String department;
    
    // Constructors
    public User() {}
    
    public User(Long id, String name, String email, String department) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.department = department;
    }
    
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    
    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + name + "', email='" + email + "', department='" + department + "'}";
    }
}

/**
 * Product entity class
 */
class Product {
    private String name;
    private Double price;
    private String category;
    private Boolean inStock;
    
    // Constructors
    public Product() {}
    
    public Product(String name, Double price, String category, Boolean inStock) {
        this.name = name;
        this.price = price;
        this.category = category;
        this.inStock = inStock;
    }
    
    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }
    
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    
    public Boolean getInStock() { return inStock; }
    public void setInStock(Boolean inStock) { this.inStock = inStock; }
    
    @Override
    public String toString() {
        return "Product{name='" + name + "', price=" + price + ", category='" + category + "', inStock=" + inStock + "}";
    }
}

/**
 * Response wrapper to demonstrate cache performance
 */
class CacheResponse<T> {
    private T data;
    private long executionTimeMs;
    private int totalServiceCalls;
    private String cacheStatus;
    
    public CacheResponse(T data, long executionTimeMs, int totalServiceCalls, String cacheStatus) {
        this.data = data;
        this.executionTimeMs = executionTimeMs;
        this.totalServiceCalls = totalServiceCalls;
        this.cacheStatus = cacheStatus;
    }
    
    // Getters
    public T getData() { return data; }
    public long getExecutionTimeMs() { return executionTimeMs; }
    public int getTotalServiceCalls() { return totalServiceCalls; }
    public String getCacheStatus() { return cacheStatus; }
}
