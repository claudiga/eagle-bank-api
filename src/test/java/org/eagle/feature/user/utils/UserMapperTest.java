package org.eagle.feature.user.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.eagle.feature.user.dto.AddressDto;
import org.eagle.feature.user.dto.CreateUserRequest;
import org.eagle.feature.user.dto.UserResponse;
import org.eagle.feature.user.entity.Address;
import org.eagle.feature.user.entity.User;
import org.junit.jupiter.api.Test;

class UserMapperTest {

    private final UserMapper mapper = new UserMapper();

    @Test
    void toEntity_copiesAllFieldsAndUsesProvidedIdHashAndTimestamp() {
        AddressDto address = new AddressDto("1 Main St", null, null, "London", "Greater London", "SW1A 1AA");
        CreateUserRequest request = new CreateUserRequest(
                "Test User", address, "+447700900000", "test@example.com", "hunter2hunter2"
        );
        Instant now = Instant.parse("2026-04-27T10:15:30Z");

        User user = mapper.toEntity(request, "usr-abc123def456", "{bcrypt}$2a$10$hash", now);

        assertThat(user.getUserId()).isEqualTo("usr-abc123def456");
        assertThat(user.getName()).isEqualTo("Test User");
        assertThat(user.getEmail()).isEqualTo("test@example.com");
        assertThat(user.getPhoneNumber()).isEqualTo("+447700900000");
        assertThat(user.getPasswordHash()).isEqualTo("{bcrypt}$2a$10$hash");
        assertThat(user.getCreatedTimestamp()).isEqualTo(now);
        assertThat(user.getUpdatedTimestamp()).isEqualTo(now);
        assertThat(user.getAddress().getLine1()).isEqualTo("1 Main St");
        assertThat(user.getAddress().getTown()).isEqualTo("London");
        assertThat(user.getAddress().getCounty()).isEqualTo("Greater London");
        assertThat(user.getAddress().getPostcode()).isEqualTo("SW1A 1AA");
    }

    @Test
    void toResponse_exposesPublicUserIdAsId_andOmitsInternalIdAndPasswordHash() {
        Instant now = Instant.parse("2026-04-27T10:15:30Z");
        User user = new User();
        user.setId(42L); // internal — must NOT leak
        user.setUserId("usr-abc123def456");
        user.setName("Test User");
        user.setAddress(new Address("1 Main St", null, null, "London", "Greater London", "SW1A 1AA"));
        user.setEmail("test@example.com");
        user.setPhoneNumber("+447700900000");
        user.setPasswordHash("{bcrypt}$2a$10$hash"); // must NOT leak
        user.setCreatedTimestamp(now);
        user.setUpdatedTimestamp(now);

        UserResponse response = mapper.toResponse(user);

        assertThat(response.id()).isEqualTo("usr-abc123def456");
        assertThat(response.name()).isEqualTo("Test User");
        assertThat(response.email()).isEqualTo("test@example.com");
        assertThat(response.phoneNumber()).isEqualTo("+447700900000");
        assertThat(response.createdTimestamp()).isEqualTo(now);
        assertThat(response.updatedTimestamp()).isEqualTo(now);
        assertThat(response.address().line1()).isEqualTo("1 Main St");
        assertThat(response.address().town()).isEqualTo("London");
        // The response record has no fields for internal id or passwordHash by design.
        // Compile-time guarantee + the integration test asserts the JSON has no "passwordHash".
    }
}
