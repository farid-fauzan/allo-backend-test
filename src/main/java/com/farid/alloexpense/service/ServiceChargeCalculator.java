package com.farid.alloexpense.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ServiceChargeCalculator {

    private final int serviceChargePct;

    public ServiceChargeCalculator(@Value("${app.github-username}") String githubUsername) {
        this.serviceChargePct = computePct(githubUsername);
    }

    private int computePct(String username) {
        int sum = username.toLowerCase()
                .chars()
                .sum();
        return sum % 10;
    }

    public int getServiceChargePct() {
        return serviceChargePct;
    }
}
