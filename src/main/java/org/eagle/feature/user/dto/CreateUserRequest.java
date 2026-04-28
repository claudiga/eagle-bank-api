package org.eagle.feature.user.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

        @NotBlank
        String name,

        @NotNull
        @Valid
        AddressDto address,

        @NotBlank
        @Pattern(regexp = "^\\+[1-9]\\d{1,14}$",
                message = "must be a valid international phone number in E.164 format")
        String phoneNumber,

        @NotBlank
        @Email
        String email,

        @NotBlank
        @Size(min = 8, message = "must be at least 8 characters")
        String password
) {
}
