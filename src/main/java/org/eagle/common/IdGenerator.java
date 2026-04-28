package org.eagle.common;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class IdGenerator {

    private static final String ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    private static final int ID_LENGTH = 12;

    private final SecureRandom random = new SecureRandom();

    public String userId() {
        return "usr-" + randomSuffix();
    }

    private String randomSuffix() {
        StringBuilder sb = new StringBuilder(ID_LENGTH);
        for (int i = 0; i < ID_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
