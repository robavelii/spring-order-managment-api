package com.multipurpose.oms.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.multipurpose.oms.dto.OrderDto;
import com.multipurpose.oms.dto.OrderItemDto;
import com.multipurpose.oms.dto.ShippingAddressDto;
import com.multipurpose.oms.model.OrderStatus;
import com.multipurpose.oms.model.ProductCategory;
import com.multipurpose.oms.repository.ProductRepository;
import com.multipurpose.oms.repository.UserRepository;
import com.multipurpose.oms.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Order API endpoints
 */
@AutoConfigureWebMvc
public class OrderIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    private String customerToken;
    private String adminToken;
    private UUID customerId;
    private UUID productId;

    @BeforeEach
    void setUp() {
        // Create test user and product data
        var customer = userRepository.findByUsername("testcustomer")
                .orElseGet(() -> createTestCustomer());
        customerId = customer.getId();
        customerToken = jwtTokenProvider.generateToken(customer.getUsername());

        var admin = userRepository.findByUsername("testadmin")
                .orElseGet(() -> createTestAdmin());
        adminToken = jwtTokenProvider.generateToken(admin.getUsername());

        var product = productRepository.findBySku("TEST-BOARD-001")
                .orElseGet(() -> createTestProduct());
        productId = product.getId();
    }

    @Test
    void shouldCreateOrderSuccessfully() throws Exception {
        OrderDto orderDto = createTestOrderDto();

        mockMvc.perform(post("/api/v1/orders")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(orderDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(OrderStatus.PENDING.name()))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()))
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items[0].productId").value(productId.toString()));
    }

    @Test
    void shouldGetOrdersByCustomer() throws Exception {
        mockMvc.perform(get("/api/v1/orders/my-orders")
                .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void shouldUpdateOrderStatus() throws Exception {
        // First create an order
        OrderDto orderDto = createTestOrderDto();
        String response = mockMvc.perform(post("/api/v1/orders")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(orderDto)))
                .andExpected(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        OrderDto createdOrder = objectMapper.readValue(response, OrderDto.class);

        // Update status
        mockMvc.perform(patch("/api/v1/orders/{id}/status", createdOrder.getId())
                .header("Authorization", "Bearer " + adminToken)
                .param("status", OrderStatus.PROCESSING.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(OrderStatus.PROCESSING.name()));
    }

    private OrderDto createTestOrderDto() {
        OrderItemDto item = OrderItemDto.builder()
                .productId(productId)
                .quantity(2)
                .build();

        ShippingAddressDto address = ShippingAddressDto.builder()
                .recipientName("John Doe")
                .phoneNumber("+1-555-0123")
                .addressLine1("123 Test St")
                .city("Test City")
                .state("CA")
                .zipCode("12345")
                .country("USA")
                .build();

        return OrderDto.builder()
                .customerId(customerId)
                .items(List.of(item))
                .shippingAddress(address)
                .notes("Test order")
                .idempotencyKey(UUID.randomUUID().toString())
                .build();
    }

    private com.multipurpose.oms.model.User createTestCustomer() {
        // Implementation would create a test customer
        return null; // Placeholder
    }

    private com.multipurpose.oms.model.User createTestAdmin() {
        // Implementation would create a test admin
        return null; // Placeholder
    }

    private com.multipurpose.oms.model.Product createTestProduct() {
        // Implementation would create a test product
        return null; // Placeholder
    }
}