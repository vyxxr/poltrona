package com.poltrona.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void halfRoundsDownToTheCent() {
        assertThat(Money.ofCents(3600).half()).isEqualTo(Money.ofCents(1800));
        assertThat(Money.ofCents(3601).half()).isEqualTo(Money.ofCents(1800));
    }

    @Test
    void addsAmounts() {
        assertThat(Money.ofCents(3600).plus(Money.ofCents(1800))).isEqualTo(Money.ofCents(5400));
    }

    @Test
    void rejectsNegativeAmounts() {
        assertThatThrownBy(() -> Money.ofCents(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
