package com.qa.common;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class TestDataGenerator {
    private static final String[] FIRST_NAMES = {
            "Alex", "Jordan", "Taylor", "Morgan", "Riley", "Casey"
    };
    private static final String[] LAST_NAMES = {
            "Smith", "Johnson", "Brown", "Davis", "Wilson", "Miller"
    };

    private TestDataGenerator() {
    }

    public static String generateCorrelationId() {
        return UUID.randomUUID().toString();
    }

    public static int randomAmount(int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("min must not be greater than max");
        }
        return (int) ThreadLocalRandom.current().nextLong(min, (long) max + 1);
    }

    public static String randomAccountNumber() {
        return Long.toString(ThreadLocalRandom.current().nextLong(1_000_000_000L, 10_000_000_000L));
    }

    public static String randomFirstName() {
        return FIRST_NAMES[ThreadLocalRandom.current().nextInt(FIRST_NAMES.length)];
    }

    public static String randomLastName() {
        return LAST_NAMES[ThreadLocalRandom.current().nextInt(LAST_NAMES.length)];
    }
}
