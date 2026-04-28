package org.eagle.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IdGeneratorTest {

    private final IdGenerator generator = new IdGenerator();

    @Test
    void userId_matchesExpectedPattern() {
        for (int i = 0; i < 100; i++) {
            assertThat(generator.userId()).matches("^usr-[A-Za-z0-9]{12}$");
        }
    }

    @Test
    void userId_isUniqueAcrossManyDraws() {
        int draws = 10_000;
        Set<String> ids = new HashSet<>(draws);
        for (int i = 0; i < draws; i++) {
            ids.add(generator.userId());
        }
        assertThat(ids).hasSize(draws);
    }
}
