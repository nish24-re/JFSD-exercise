package com.training.userregistration.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.userregistration.dto.RegisterRequest;
import com.training.userregistration.dto.UpdateUserRequest;
import com.training.userregistration.dto.UserResponse;
import com.training.userregistration.exception.DuplicateEmailException;
import com.training.userregistration.exception.ResourceNotFoundException;
import com.training.userregistration.model.Status;
import com.training.userregistration.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserService userService;

    @Test
    void register_returns201WhenValid() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Aarav");
        request.setLastName("Kumar");
        request.setEmail("aarav@example.com");
        request.setPassword("SecretPass123");
        request.setMobileNumber("9876543210");

        UserResponse response = new UserResponse(
                "user-1", "Aarav", "Kumar", "aarav@example.com", "9876543210", Status.ACTIVE);
        when(userService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User registered successfully"))
                .andExpect(jsonPath("$.data.id").value("user-1"))
                .andExpect(jsonPath("$.data.email").value("aarav@example.com"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    void register_returns400WhenValidationFails() throws Exception {
        RegisterRequest invalid = new RegisterRequest();
        invalid.setFirstName("");
        invalid.setLastName("Kumar");
        invalid.setEmail("not-an-email");
        invalid.setPassword("short");
        invalid.setMobileNumber("12345");

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.details.firstName").exists())
                .andExpect(jsonPath("$.details.email").exists())
                .andExpect(jsonPath("$.details.password").exists())
                .andExpect(jsonPath("$.details.mobileNumber").exists());
    }

    @Test
    void register_returns409WhenEmailIsDuplicate() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Aarav");
        request.setLastName("Kumar");
        request.setEmail("aarav@example.com");
        request.setPassword("SecretPass123");
        request.setMobileNumber("9876543210");

        when(userService.register(any(RegisterRequest.class)))
                .thenThrow(new DuplicateEmailException("An account with this email already exists"));

        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("An account with this email already exists"));
    }

    @Test
    void getAllUsers_returns200AndList() throws Exception {
        UserResponse response = new UserResponse(
                "user-1", "Aarav", "Kumar", "aarav@example.com", "9876543210", Status.ACTIVE);
        when(userService.getAllUsers()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("user-1"));
    }

    @Test
    void getUserById_returns404WhenNotFound() throws Exception {
        when(userService.getUserById("unknown"))
                .thenThrow(new ResourceNotFoundException("User not found with id: unknown"));

        mockMvc.perform(get("/api/users/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("User not found with id: unknown"));
    }

    @Test
    void updateUser_returns200WhenValid() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest();
        request.setFirstName("Aarav");
        request.setLastName("Sharma");
        request.setEmail("aarav.sharma@example.com");
        request.setMobileNumber("9988776655");
        request.setStatus(Status.INACTIVE);

        UserResponse updated = new UserResponse(
                "user-1", "Aarav", "Sharma", "aarav.sharma@example.com", "9988776655", Status.INACTIVE);
        when(userService.updateUser(eq("user-1"), any(UpdateUserRequest.class))).thenReturn(updated);

        mockMvc.perform(put("/api/users/user-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));
    }

    @Test
    void deleteUser_returns200WhenDeleted() throws Exception {
        doNothing().when(userService).deleteUser("user-1");

        mockMvc.perform(delete("/api/users/user-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("User deleted successfully"));
    }
}
