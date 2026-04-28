package org.eagle.feature.user.utils;

import java.time.Instant;
import org.eagle.feature.user.dto.AddressDto;
import org.eagle.feature.user.dto.CreateUserRequest;
import org.eagle.feature.user.dto.UserResponse;
import org.eagle.feature.user.entity.Address;
import org.eagle.feature.user.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(CreateUserRequest request, String userId, String passwordHash, Instant now) {
        User user = new User();
        user.setUserId(userId);
        user.setName(request.name());
        user.setAddress(toAddress(request.address()));
        user.setEmail(request.email());
        user.setPhoneNumber(request.phoneNumber());
        user.setPasswordHash(passwordHash);
        user.setCreatedTimestamp(now);
        user.setUpdatedTimestamp(now);
        return user;
    }

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getUserId(),
                user.getName(),
                toAddressDto(user.getAddress()),
                user.getPhoneNumber(),
                user.getEmail(),
                user.getCreatedTimestamp(),
                user.getUpdatedTimestamp()
        );
    }

    public Address toAddress(AddressDto dto) {
        return new Address(
                dto.line1(),
                dto.line2(),
                dto.line3(),
                dto.town(),
                dto.county(),
                dto.postcode()
        );
    }

    private AddressDto toAddressDto(Address address) {
        return new AddressDto(
                address.getLine1(),
                address.getLine2(),
                address.getLine3(),
                address.getTown(),
                address.getCounty(),
                address.getPostcode()
        );
    }
}
