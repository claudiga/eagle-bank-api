package org.eagle.feature.user.controller;

import jakarta.validation.Valid;
import org.eagle.common.error.ForbiddenException;
import org.eagle.feature.user.dto.CreateUserRequest;
import org.eagle.feature.user.dto.UpdateUserRequest;
import org.eagle.feature.user.dto.UserResponse;
import org.eagle.feature.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUser(@PathVariable String userId, Authentication auth) {
        requireSelf(auth, userId);
        return ResponseEntity.ok(userService.getUser(userId));
    }

    @PatchMapping("/{userId}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable String userId,
            @Valid @RequestBody UpdateUserRequest request,
            Authentication auth) {
        requireSelf(auth, userId);
        return ResponseEntity.ok(userService.updateUser(userId, request));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable String userId, Authentication auth) {
        requireSelf(auth, userId);
        userService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    private void requireSelf(Authentication auth, String userId) {
        if (!auth.getName().equals(userId)) {
            throw new ForbiddenException();
        }
    }
}
