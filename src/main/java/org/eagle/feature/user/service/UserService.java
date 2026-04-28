package org.eagle.feature.user.service;

import java.time.Instant;
import org.eagle.common.IdGenerator;
import org.eagle.common.error.DuplicateEmailException;
import org.eagle.common.error.UserNotFoundException;
import org.eagle.feature.user.dto.CreateUserRequest;
import org.eagle.feature.user.dto.UpdateUserRequest;
import org.eagle.feature.user.dto.UserResponse;
import org.eagle.feature.user.entity.User;
import org.eagle.feature.user.repository.UserRepository;
import org.eagle.feature.user.utils.UserMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final IdGenerator idGenerator;
    private final UserMapper userMapper;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            IdGenerator idGenerator,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.idGenerator = idGenerator;
        this.userMapper = userMapper;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException();
        }
        try {
            User user = userMapper.toEntity(
                    request,
                    idGenerator.userId(),
                    passwordEncoder.encode(request.password()),
                    Instant.now()
            );
            User saved = userRepository.save(user);
            return userMapper.toResponse(saved);
        } catch (DataIntegrityViolationException e) {
            // Race-condition fallback: a concurrent insert can pass the existsByEmail check
            // and only fail at the DB unique constraint. Map to the same exception so the
            // response is identical and the caller can't distinguish from the pre-check path.
            throw new DuplicateEmailException();
        }
    }

    public UserResponse getUser(String userId) {
        return userRepository.findByUserId(userId)
                .map(userMapper::toResponse)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional
    public UserResponse updateUser(String userId, UpdateUserRequest request) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        if (request.name() != null) user.setName(request.name());
        if (request.address() != null) user.setAddress(userMapper.toAddress(request.address()));
        if (request.phoneNumber() != null) user.setPhoneNumber(request.phoneNumber());
        if (request.email() != null && !request.email().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.email())) {
                throw new DuplicateEmailException();
            }
            user.setEmail(request.email());
        }
        user.setUpdatedTimestamp(Instant.now());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(String userId) {
        User user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        userRepository.delete(user);
    }
}
