package com.ultikits.plugins.essentials.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class BanDurationTest {
    @ParameterizedTest
    @ValueSource(strings = {
            "9223372036854775808s", // number exceeds long
            "9223372036854776s",    // seconds exceed the millisecond range
            "2635249153387078803w", // multiplying by seven wraps to five days
            "9223372036854775s1s",  // sum exceeds Long.MAX_VALUE
            "9223372036854775s9223372036854775s2s" // sum wraps back to positive
    })
    void rejectsOverflow(String duration) {
        assertThat(BanService.parseDuration(duration)).isEqualTo(-1);
    }

    @Test
    void acceptsExactlyTheLastRepresentableExpiry() {
        long now = 1_700_000_000_807L;
        long duration = BanService.parseDuration("9223370336854775s");
        assertThat(BanService.expirationTime(now, duration)).isEqualTo(Long.MAX_VALUE);
        assertThatExceptionOfType(ArithmeticException.class).isThrownBy(() -> BanService.expirationTime(now, duration + 1));
    }

    @Test
    void acceptsLargestWholeSecondDurationInMilliseconds() {
        assertThat(BanService.parseDuration("9223372036854774s1s"))
                .isEqualTo(9_223_372_036_854_775_000L);
    }
}
