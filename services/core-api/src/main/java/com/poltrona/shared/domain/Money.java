package com.poltrona.shared.domain;

public record Money(long cents) {

    public Money {
        if (cents < 0) {
            throw new IllegalArgumentException("Money cannot be negative: " + cents);
        }
    }

    public static Money ofCents(long cents) {
        return new Money(cents);
    }

    public Money plus(Money other) {
        return new Money(cents + other.cents);
    }

    /** BR14: rounds down to the cent. */
    public Money half() {
        return new Money(cents / 2);
    }

    public boolean isZero() {
        return cents == 0;
    }
}
