package com.multipurpose.oms.config;

import com.multipurpose.oms.security.CustomUserDetailsService;
import com.multipurpose.oms.security.JwtTokenProvider;
import com.multipurpose.oms.security.jwt.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SecurityBeanConfig {

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtTokenProvider tokenProvider, 
                                                          CustomUserDetailsService userDetailsService) {
        return new JwtAuthenticationFilter(tokenProvider, userDetailsService);
    }
}
