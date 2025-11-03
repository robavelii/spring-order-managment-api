package com.multipurpose.oms.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.multipurpose.oms.model.Role;
import com.multipurpose.oms.model.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private UUID id;
    
    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    private String username;
    
    @NotBlank(message = "Email is required")
    @Email(message = "Email should be valid")
    private String email;
    
    @NotBlank(message = "First name is required")
    private String firstName;
    
    @NotBlank(message = "Last name is required")
    private String lastName;
    
    @JsonIgnore
    private String password;
    
    private Set<RoleName> roles;
    
    private boolean enabled;
    
    // Mapper method to convert entity to DTO
    public static UserDto fromEntity(com.multipurpose.oms.model.User user) {
        return UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .enabled(user.isEnabled())
                .roles(user.getRoles().stream()
                        .map(Role::getName)
                        .collect(Collectors.toSet()))
                .build();
    }
    
    // Mapper method to convert DTO to entity
    public com.multipurpose.oms.model.User toEntity() {
        return com.multipurpose.oms.model.User.builder()
                .id(this.id)
                .username(this.username)
                .email(this.email)
                .firstName(this.firstName)
                .lastName(this.lastName)
                .password(this.password)
                .enabled(this.enabled)
                .build();
    }
}
