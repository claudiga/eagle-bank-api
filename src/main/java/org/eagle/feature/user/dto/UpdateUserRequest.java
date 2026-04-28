package org.eagle.feature.user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

public record UpdateUserRequest(
        String name,
        @Valid AddressDto address,
        @Pattern(regexp = "^\\+[1-9]\\d{1,14}$", message = "must be a valid international phone number in E.164 format")
        String phoneNumber,
        @Email String email
) {}
