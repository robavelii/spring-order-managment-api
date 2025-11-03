package com.multipurpose.oms.dto;

import com.multipurpose.oms.model.ShippingAddress;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShippingAddressDto {
    
    private UUID id;
    
    @NotBlank(message = "Recipient name is required")
    @Size(max = 200, message = "Recipient name must not exceed 200 characters")
    private String recipientName;
    
    @NotBlank(message = "Phone number is required")
    @Size(max = 20, message = "Phone number must not exceed 20 characters")
    private String phoneNumber;
    
    @Email(message = "Email should be valid")
    private String email;
    
    @NotBlank(message = "Address line 1 is required")
    @Size(max = 500, message = "Address line 1 must not exceed 500 characters")
    private String addressLine1;
    
    @Size(max = 500, message = "Address line 2 must not exceed 500 characters")
    private String addressLine2;
    
    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;
    
    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;
    
    @NotBlank(message = "Zip code is required")
    @Size(max = 20, message = "Zip code must not exceed 20 characters")
    private String zipCode;
    
    @NotBlank(message = "Country is required")
    @Size(max = 50, message = "Country must not exceed 50 characters")
    private String country;
    
    @Size(max = 1000, message = "Delivery instructions must not exceed 1000 characters")
    private String deliveryInstructions;
    
    // Mapper methods
    public static ShippingAddressDto fromEntity(ShippingAddress address) {
        return ShippingAddressDto.builder()
                .id(address.getId())
                .recipientName(address.getRecipientName())
                .phoneNumber(address.getPhoneNumber())
                .email(address.getEmail())
                .addressLine1(address.getAddressLine1())
                .addressLine2(address.getAddressLine2())
                .city(address.getCity())
                .state(address.getState())
                .zipCode(address.getZipCode())
                .country(address.getCountry())
                .deliveryInstructions(address.getDeliveryInstructions())
                .build();
    }
    
    public ShippingAddress toEntity() {
        return ShippingAddress.builder()
                .id(this.id)
                .recipientName(this.recipientName)
                .phoneNumber(this.phoneNumber)
                .email(this.email)
                .addressLine1(this.addressLine1)
                .addressLine2(this.addressLine2)
                .city(this.city)
                .state(this.state)
                .zipCode(this.zipCode)
                .country(this.country)
                .deliveryInstructions(this.deliveryInstructions)
                .build();
    }
}
