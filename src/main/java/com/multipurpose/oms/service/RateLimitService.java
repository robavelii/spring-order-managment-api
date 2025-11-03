package com.multipurpose.oms.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Distributed rate limiting service using Redis
 * This ensures rate limits work correctly across multiple application instances
 */
@Slf4j
@Service
public class RateLimitService {

    private final ProxyManager<String> proxyManager;
    private final boolean useDistributed;

    public RateLimitService(@Autowired(required = false) ProxyManager<String> proxyManager) {
        this.proxyManager = proxyManager;
        this.useDistributed = proxyManager != null;
        
        if (useDistributed) {
            log.info("Using distributed rate limiting with Redis");
        } else {
            log.warn("ProxyManager not available - rate limiting will be in-memory only. " +
                    "This is NOT suitable for production with multiple instances!");
        }
    }

    /**
     * Get or create a rate limit bucket for a given key
     * 
     * @param key Unique identifier (e.g., username, IP address)
     * @param maxAttempts Maximum number of attempts allowed
     * @param refillDuration Duration before tokens are refilled
     * @return Bucket for rate limiting
     */
    public Bucket resolveBucket(String key, int maxAttempts, Duration refillDuration) {
        if (useDistributed) {
            return resolveDistributedBucket(key, maxAttempts, refillDuration);
        } else {
            // Fallback to simple bucket (not distributed)
            log.debug("Creating non-distributed bucket for key: {}", key);
            return createBucket(maxAttempts, refillDuration);
        }
    }

    private Bucket resolveDistributedBucket(String key, int maxAttempts, Duration refillDuration) {
        String bucketKey = "rate-limit:" + key;
        
        Supplier<BucketConfiguration> configSupplier = () -> {
            Bandwidth limit = Bandwidth.classic(
                    maxAttempts,
                    Refill.intervally(maxAttempts, refillDuration)
            );
            return BucketConfiguration.builder()
                    .addLimit(limit)
                    .build();
        };

        return proxyManager.builder().build(bucketKey, configSupplier);
    }

    private Bucket createBucket(int maxAttempts, Duration refillDuration) {
        Bandwidth limit = Bandwidth.classic(
                maxAttempts,
                Refill.intervally(maxAttempts, refillDuration)
        );
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    /**
     * Check if an action is allowed for the given key
     * 
     * @param key Unique identifier
     * @param maxAttempts Maximum attempts allowed
     * @param refillDuration Refill duration
     * @return true if action is allowed, false if rate limit exceeded
     */
    public boolean tryConsume(String key, int maxAttempts, Duration refillDuration) {
        Bucket bucket = resolveBucket(key, maxAttempts, refillDuration);
        return bucket.tryConsume(1);
    }

    /**
     * Reset rate limit for a given key (e.g., after successful login)
     * Only works with distributed buckets
     */
    public void reset(String key) {
        if (useDistributed) {
            String bucketKey = "rate-limit:" + key;
            // Remove the bucket from Redis to reset it
            try {
                proxyManager.removeProxy(bucketKey);
                log.debug("Reset rate limit for key: {}", key);
            } catch (Exception e) {
                log.warn("Failed to reset rate limit for key: {}", key, e);
            }
        }
    }
}
