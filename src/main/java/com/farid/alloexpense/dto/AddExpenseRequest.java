package com.farid.alloexpense.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

public class AddExpenseRequest {

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than zero")
    private BigDecimal amount;

    @NotNull(message = "Payer participant ID is required")
    private Long paidByParticipantId;

    @NotEmpty(message = "At least one beneficiary is required")
    private List<@NotNull(message = "Beneficiary participant ID must not be null") Long> beneficiaryParticipantIds;

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Long getPaidByParticipantId() { return paidByParticipantId; }
    public void setPaidByParticipantId(Long paidByParticipantId) { this.paidByParticipantId = paidByParticipantId; }
    public List<Long> getBeneficiaryParticipantIds() { return beneficiaryParticipantIds; }
    public void setBeneficiaryParticipantIds(List<Long> beneficiaryParticipantIds) { this.beneficiaryParticipantIds = beneficiaryParticipantIds; }
}
