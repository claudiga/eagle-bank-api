package org.eagle.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
class PasswordEncoderSaltingTest {

    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void encoder_producesDifferentHashesForTheSamePassword() {
        String raw = "hunter2hunter2";
        String first = passwordEncoder.encode(raw);
        String second = passwordEncoder.encode(raw);

        assertThat(first).isNotEqualTo(second);
        assertThat(passwordEncoder.matches(raw, first)).isTrue();
        assertThat(passwordEncoder.matches(raw, second)).isTrue();
    }

    @Test
    void encoder_producesBcryptPrefixedHash() {
        String hash = passwordEncoder.encode("hunter2hunter2");
        assertThat(hash).startsWith("{bcrypt}$2a$");
    }
}
