package com.multipurpose.oms.service;

import com.multipurpose.oms.dto.JwtAuthenticationResponse;
import com.multipurpose.oms.dto.LoginRequest;
import com.multipurpose.oms.dto.UserDto;
import com.multipurpose.oms.exception.AuthenticationException;
import com.multipurpose.oms.model.User;
import com.multipurpose.oms.repository.UserRepository;
import com.multipurpose.oms.security.CustomUserDetailsService;
import com.multipurpose.oms.security.JwtTokenProvider;
import com.multipurpose.oms.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;
    private final CustomUserDetailsService customUserDetailsService;
    private final RateLimitService rateLimitService;

    // Rate limiting configuration
    private static final int MAX_ATTEMPTS = 5;
    private static final int REFILL_DURATION_MINUTES = 15;

    @Transactional
    public JwtAuthenticationResponse authenticateUser(LoginRequest loginRequest) {
        String identifier = loginRequest.getUsernameOrEmail();
        
        // Check distributed rate limiting
        if (!rateLimitService.tryConsume(identifier, MAX_ATTEMPTS, Duration.ofMinutes(REFILL_DURATION_MINUTES))) {
            log.warn("Too many login attempts for user: {}", identifier);
            throw new AuthenticationException("Too many login attempts. Please try again later.");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            identifier,
                            loginRequest.getPassword()
                    )
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            
            // Generate JWT token
            String accessToken = tokenProvider.generateToken(authentication);
            String refreshToken = tokenProvider.generateRefreshToken(authentication);
            
            // Get user details
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            UserDto user = userService.getUserById(userPrincipal.getId());
            
            // Reset rate limiting on successful login (distributed)
            rateLimitService.reset(identifier);
            
            return JwtAuthenticationResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .user(user)
                    .build();
                    
        } catch (org.springframework.security.core.AuthenticationException e) {
            log.error("Authentication failed for user: {}", identifier, e);
            throw new AuthenticationException("Invalid username or password");
        }
    }

    @Transactional
    public JwtAuthenticationResponse registerUser(UserDto userDto) {
        // Check if username or email already exists
        if (userService.existsByUsername(userDto.getUsername())) {
            throw new AuthenticationException("Username is already taken!");
        }

        if (userService.existsByEmail(userDto.getEmail())) {
            throw new AuthenticationException("Email is already in use!");
        }

        // Create new user (this will hash the password)
        UserDto newUser = userService.createUser(userDto);
        
        // Load the user details and create authentication directly (no need to re-authenticate)
        UserPrincipal userPrincipal = (UserPrincipal) customUserDetailsService.loadUserByUsername(userDto.getUsername());
        
        // Create authentication object directly
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userPrincipal,
                null,
                userPrincipal.getAuthorities()
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        // Generate JWT token
        String accessToken = tokenProvider.generateToken(authentication);
        String refreshToken = tokenProvider.generateRefreshToken(authentication);
        
        return JwtAuthenticationResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .user(newUser)
                .build();
    }

    public JwtAuthenticationResponse refreshToken(String refreshToken) {
        if (!tokenProvider.validateJwtToken(refreshToken)) {
            throw new AuthenticationException("Invalid refresh token");
        }

        String username = tokenProvider.getUserNameFromJwtToken(refreshToken);
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AuthenticationException("User not found with username: " + username));

        UserPrincipal userPrincipal = UserPrincipal.create(user);
        String newAccessToken = tokenProvider.generateToken(userPrincipal);
        String newRefreshToken = tokenProvider.generateRefreshToken(userPrincipal);
        
        return JwtAuthenticationResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .user(UserDto.fromEntity(user))
                .build();
    }
}
