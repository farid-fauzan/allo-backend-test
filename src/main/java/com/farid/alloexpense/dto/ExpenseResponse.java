package com.farid.alloexpense.dto;

import java.math.BigDecimal;
import java.util.List;

public class ExpenseResponse {
    private Long id;
    private String description;
    private BigDecimal amount;
    private String paidBy;
    private List<String> beneficiaries;

    public ExpenseResponse(Long id, String description, BigDecimal amount, String paidBy, List<String> beneficiaries) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.paidBy = paidBy;
        this.beneficiaries = beneficiaries;
    }

    public Long getId() { return id; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public String getPaidBy() { return paidBy; }
    public List<String> getBeneficiaries() { return beneficiaries; }
}
