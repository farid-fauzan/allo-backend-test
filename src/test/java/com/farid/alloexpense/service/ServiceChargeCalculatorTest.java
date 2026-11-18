package com.farid.alloexpense.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ServiceChargeCalculatorTest {

    @Test
    void githubUsernameFaridFauzan_yieldsEightPercent() {
        // "farid-fauzan" → sum of ASCII = 1208 → 1208 % 10 = 8
        assertEquals(8, new ServiceChargeCalculator("farid-fauzan").getServiceChargePct());
    }

    @Test
    void usernameIsCaseInsensitive() {
        assertEquals(8, new ServiceChargeCalculator("Farid-Fauzan").getServiceChargePct());
    }

    @Test
    void exampleFromSpec_johndoe47_yieldsZeroPercent() {
        // "johndoe47" → sum = 850 → 0
        assertEquals(0, new ServiceChargeCalculator("johndoe47").getServiceChargePct());
    }
}
