package com.farid.alloexpense.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

public class SettlementResponse {
    private Long groupId;
    private String groupName;
    private BigDecimal totalExpenses;
    private int serviceChargePct;
    private BigDecimal serviceChargeAmount;
    private BigDecimal grandTotal;
    private List<DebtEntry> settlements;

    public SettlementResponse(Long groupId, String groupName, BigDecimal totalExpenses,
                               int serviceChargePct, BigDecimal serviceChargeAmount,
                               BigDecimal grandTotal, List<DebtEntry> settlements) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.totalExpenses = totalExpenses;
        this.serviceChargePct = serviceChargePct;
        this.serviceChargeAmount = serviceChargeAmount;
        this.grandTotal = grandTotal;
        this.settlements = settlements;
    }

    public Long getGroupId() { return groupId; }
    public String getGroupName() { return groupName; }
    public BigDecimal getTotalExpenses() { return totalExpenses; }
    @JsonProperty("service_charge_pct")
    public int getServiceChargePct() { return serviceChargePct; }
    @JsonProperty("service_charge_amount")
    public BigDecimal getServiceChargeAmount() { return serviceChargeAmount; }
    public BigDecimal getGrandTotal() { return grandTotal; }
    public List<DebtEntry> getSettlements() { return settlements; }

    public static class DebtEntry {
        private String from;
        private String to;
        private BigDecimal amount;

        public DebtEntry(String from, String to, BigDecimal amount) {
            this.from = from;
            this.to = to;
            this.amount = amount;
        }

        public String getFrom() { return from; }
        public String getTo() { return to; }
        public BigDecimal getAmount() { return amount; }
    }
}
