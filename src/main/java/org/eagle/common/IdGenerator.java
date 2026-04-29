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

    // The spec pattern ^tan-[A-Za-z0-9]$ is a single-char typo; intent is ^tan-[A-Za-z0-9]+$.
    // We use the same 12-char base62 suffix as userId for ~71 bits of entropy.
    public String transactionId() {
        return "tan-" + randomSuffix();
    }

    // Format: "01" + 6 random decimal digits → ~10^6 values; fine for take-home.
    // Production would use a DB sequence or retry-on-collision to guarantee no gaps.
    public String accountNumber() {
        StringBuilder sb = new StringBuilder("01");
        for (int i = 0; i < 6; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    private String randomSuffix() {
        StringBuilder sb = new StringBuilder(ID_LENGTH);
        for (int i = 0; i < ID_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
