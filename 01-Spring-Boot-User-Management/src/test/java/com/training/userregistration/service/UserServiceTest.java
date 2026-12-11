package com.training.userregistration.service;

import com.training.userregistration.dto.RegisterRequest;
import com.training.userregistration.dto.UpdateUserRequest;
import com.training.userregistration.dto.UserResponse;
import com.training.userregistration.exception.DuplicateEmailException;
import com.training.userregistration.exception.ResourceNotFoundException;
import com.training.userregistration.model.Status;
import com.training.userregistration.model.User;
import com.training.userregistration.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private PasswordEncoder passwordEncoder;
    private UserService userService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void register_hashesPasswordNormalizesEmailAndReturnsActiveUser() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("  Aarav ");
        request.setLastName(" Kumar ");
        request.setEmail("  AARAV@Example.COM ");
        request.setPassword("SecretPass123");
        request.setMobileNumber("9876543210");

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            saved.setId("675000000000000000000001");
            return saved;
        });

        UserResponse response = userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User persisted = captor.getValue();

        assertEquals("Aarav", persisted.getFirstName());
        assertEquals("Kumar", persisted.getLastName());
        assertEquals("aarav@example.com", persisted.getEmail());
        assertNotEquals("SecretPass123", persisted.getPassword());
        assertTrue(passwordEncoder.matches("SecretPass123", persisted.getPassword()));
        assertEquals(Status.ACTIVE, persisted.getStatus());

        assertEquals("675000000000000000000001", response.id());
        assertEquals("aarav@example.com", response.email());
        assertEquals(Status.ACTIVE, response.status());
    }

    @Test
    void register_throwsDuplicateEmailExceptionWhenEmailExists() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Aarav");
        request.setLastName("Kumar");
        request.setEmail("aarav@example.com");
        request.setPassword("SecretPass123");
        request.setMobileNumber("9876543210");

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.register(request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void getAllUsers_returnsMappedList() {
        User u1 = new User("Priya", "Nair", "priya@example.com", "hashed", "9123456780", Status.ACTIVE);
        u1.setId("1");
        User u2 = new User("Vikram", "Rao", "vikram@example.com", "hashed", "9123456781", Status.INACTIVE);
        u2.setId("2");

        when(userRepository.findAll()).thenReturn(List.of(u1, u2));

        List<UserResponse> users = userService.getAllUsers();

        assertEquals(2, users.size());
        assertEquals("priya@example.com", users.get(0).email());
        assertEquals(Status.INACTIVE, users.get(1).status());
    }

    @Test
    void getUserById_throwsNotFoundWhenMissing() {
        when(userRepository.findById("missing-id")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.getUserById("missing-id"));
    }

    @Test
    void updateUser_updatesFieldsAndStatusWhenValid() {
        User existing = new User("Aarav", "Kumar", "aarav@example.com", "hashed", "9876543210", Status.ACTIVE);
        existing.setId("user-1");

        UpdateUserRequest request = new UpdateUserRequest();
        request.setFirstName("Aarav");
        request.setLastName("Sharma");
        request.setEmail("AARAV.SHARMA@example.com");
        request.setMobileNumber("9988776655");
        request.setStatus(Status.INACTIVE);

        when(userRepository.findById("user-1")).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("aarav.sharma@example.com", "user-1")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = userService.updateUser("user-1", request);

        assertEquals("Sharma", updated.lastName());
        assertEquals("aarav.sharma@example.com", updated.email());
        assertEquals("9988776655", updated.mobileNumber());
        assertEquals(Status.INACTIVE, updated.status());
    }

    @Test
    void updateUser_throwsDuplicateEmailWhenUsedByAnotherUser() {
        User existing = new User("Aarav", "Kumar", "aarav@example.com", "hashed", "9876543210", Status.ACTIVE);
        existing.setId("user-1");

        UpdateUserRequest request = new UpdateUserRequest();
        request.setFirstName("Aarav");
        request.setLastName("Kumar");
        request.setEmail("other@example.com");
        request.setMobileNumber("9876543210");
        request.setStatus(Status.ACTIVE);

        when(userRepository.findById("user-1")).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("other@example.com", "user-1")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> userService.updateUser("user-1", request));
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUser_deletesExistingUser() {
        User existing = new User("Aarav", "Kumar", "aarav@example.com", "hashed", "9876543210", Status.ACTIVE);
        existing.setId("user-1");

        when(userRepository.findById("user-1")).thenReturn(Optional.of(existing));

        userService.deleteUser("user-1");

        verify(userRepository).delete(existing);
    }
}
