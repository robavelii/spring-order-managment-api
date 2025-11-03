package com.multipurpose.oms.service;

import com.multipurpose.oms.dto.JwtAuthenticationResponse;
import com.multipurpose.oms.dto.LoginRequest;
import com.multipurpose.oms.dto.UserDto;
import com.multipurpose.oms.exception.AuthenticationException;
import com.multipurpose.oms.model.User;
import com.multipurpose.oms.repository.UserRepository;
import com.multipurpose.oms.security.JwtTokenProvider;
import com.multipurpose.oms.security.UserPrincipal;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Bucket4j;
import io.github.bucket4j.Refill;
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
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserService userService;

    // In-memory rate limiting buckets (in production, use Redis for distributed rate limiting)
    private final Map<String, Bucket> loginBuckets = new ConcurrentHashMap<>();
    private final int MAX_ATTEMPTS = 5;
    private final int REFILL_DURATION_MINUTES = 15;

    @Transactional
    public JwtAuthenticationResponse authenticateUser(LoginRequest loginRequest) {
        // Check rate limiting
        Bucket bucket = loginBuckets.computeIfAbsent(
                loginRequest.getUsernameOrEmail(),
                k -> createNewBucket()
        );

        if (!bucket.tryConsume(1)) {
            log.warn("Too many login attempts for user: {}", loginRequest.getUsernameOrEmail());
            throw new AuthenticationException("Too many login attempts. Please try again later.");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsernameOrEmail(),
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
            
            // Clear rate limiting on successful login
            loginBuckets.remove(loginRequest.getUsernameOrEmail());
            
            return JwtAuthenticationResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .user(user)
                    .build();
                    
        } catch (org.springframework.security.core.AuthenticationException e) {
            log.error("Authentication failed for user: {}", loginRequest.getUsernameOrEmail(), e);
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

        // Create new user
        UserDto newUser = userService.createUser(userDto);
        
        // Authenticate the user
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        userDto.getUsername(),
                        userDto.getPassword()
                )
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

    private Bucket createNewBucket() {
        return Bucket4j.builder()
                .addLimit(Bandwidth.simple(MAX_ATTEMPTS, 
                        Duration.ofMinutes(REFILL_DURATION_MINUTES)))
                .build();
    }
}
