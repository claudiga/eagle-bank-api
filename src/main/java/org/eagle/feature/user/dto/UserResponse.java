package org.eagle.feature.user.dto;

import java.time.Instant;

public record UserResponse(
        String id,
        String name,
        AddressDto address,
        String phoneNumber,
        String email,
        Instant createdTimestamp,
        Instant updatedTimestamp
) {
}
