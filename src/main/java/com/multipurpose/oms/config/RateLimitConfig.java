package com.multipurpose.oms.config;

import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Configuration for distributed rate limiting using Redis
 * This ensures rate limits work correctly across multiple application instances
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class RateLimitConfig {

    @Value("${spring.redis.host:localhost}")
    private String redisHost;

    @Value("${spring.redis.port:6379}")
    private int redisPort;

    @Value("${spring.redis.password:}")
    private String redisPassword;

    /**
     * Redis-based ProxyManager for distributed rate limiting
     * Only active when Redis is available and rate limiting is enabled
     */
    @Bean
    @Profile("!test")
    @ConditionalOnProperty(name = "app.rate-limit.enabled", havingValue = "true", matchIfMissing = false)
    public ProxyManager<String> proxyManager() {
        try {
            // Build Redis URI
            String redisUri = buildRedisUri();
            log.info("Connecting to Redis at: {}:{}", redisHost, redisPort);
            
            // Create Redis client
            RedisClient redisClient = RedisClient.create(redisUri);
            
            // Create connection with proper codec
            StatefulRedisConnection<String, byte[]> connection = redisClient.connect(
                RedisCodec.of(StringCodec.UTF8, ByteArrayCodec.INSTANCE)
            );
            
            // Test connection
            connection.sync().ping();
            log.info("Successfully connected to Redis for rate limiting");
            
            // Create and return ProxyManager
            return LettuceBasedProxyManager.builderFor(connection)
                    .build();
        } catch (Exception e) {
            log.error("Failed to connect to Redis for rate limiting: {}", e.getMessage());
            throw new RuntimeException("Redis connection failed for rate limiting", e);
        }
    }

    private String buildRedisUri() {
        if (redisPassword != null && !redisPassword.isEmpty()) {
            return String.format("redis://:%s@%s:%d", redisPassword, redisHost, redisPort);
        }
        return String.format("redis://%s:%d", redisHost, redisPort);
    }
}