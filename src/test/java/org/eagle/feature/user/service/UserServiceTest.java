package org.eagle.feature.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.eagle.common.IdGenerator;
import org.eagle.common.error.DuplicateEmailException;
import org.eagle.feature.account.repository.AccountRepository;
import org.eagle.feature.user.dto.AddressDto;
import org.eagle.feature.user.dto.CreateUserRequest;
import org.eagle.feature.user.dto.UserResponse;
import org.eagle.feature.user.entity.User;
import org.eagle.feature.user.repository.UserRepository;
import org.eagle.feature.user.utils.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private IdGenerator idGenerator;

    private UserService userService;

    private static CreateUserRequest validRequest() {
        return new CreateUserRequest(
                "Test User",
                new AddressDto("1 Main St", null, null, "London", "Greater London", "SW1A 1AA"),
                "+447700900000",
                "test@example.com",
                "hunter2hunter2"
        );
    }

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, accountRepository, passwordEncoder, idGenerator, new UserMapper());
    }

    @Test
    void createUser_happyPath_persistsHashedPasswordAndReturnsResponseWithPublicId() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(idGenerator.userId()).thenReturn("usr-abc123def456");
        when(passwordEncoder.encode("hunter2hunter2")).thenReturn("{bcrypt}$2a$10$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.createUser(validRequest());

        assertThat(response.id()).isEqualTo("usr-abc123def456");
        assertThat(response.email()).isEqualTo("test@example.com");

        ArgumentCaptor<User> savedCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedCaptor.capture());
        User saved = savedCaptor.getValue();
        assertThat(saved.getUserId()).isEqualTo("usr-abc123def456");
        assertThat(saved.getPasswordHash()).isEqualTo("{bcrypt}$2a$10$hash");
        assertThat(saved.getPasswordHash()).isNotEqualTo("hunter2hunter2");
        assertThat(saved.getCreatedTimestamp()).isNotNull();
        assertThat(saved.getUpdatedTimestamp()).isEqualTo(saved.getCreatedTimestamp());
    }

    @Test
    void createUser_emailAlreadyExists_throwsDuplicateEmailException_andDoesNotPersist() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(validRequest()))
                .isInstanceOf(DuplicateEmailException.class);

        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
        verify(idGenerator, never()).userId();
    }

    @Test
    void createUser_raceCondition_dataIntegrityViolationOnSave_throwsDuplicateEmail() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(idGenerator.userId()).thenReturn("usr-abc123def456");
        when(passwordEncoder.encode("hunter2hunter2")).thenReturn("{bcrypt}$2a$10$hash");
        when(userRepository.save(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("unique constraint"));

        assertThatThrownBy(() -> userService.createUser(validRequest()))
                .isInstanceOf(DuplicateEmailException.class);
    }
}
