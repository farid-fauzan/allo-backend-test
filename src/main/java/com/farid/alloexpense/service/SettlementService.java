package com.farid.alloexpense.service;

import com.farid.alloexpense.dto.SettlementResponse;
import com.farid.alloexpense.model.Expense;
import com.farid.alloexpense.model.ExpenseParticipant;
import com.farid.alloexpense.model.Group;
import com.farid.alloexpense.model.Participant;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class SettlementService {

    private final ServiceChargeCalculator serviceChargeCalculator;

    public SettlementService(ServiceChargeCalculator serviceChargeCalculator) {
        this.serviceChargeCalculator = serviceChargeCalculator;
    }

    public SettlementResponse calculate(Group group, List<Expense> expenses) {
        Map<Long, BigDecimal> balance = new HashMap<>();
        Map<Long, String> nameById = new HashMap<>();

        for (Participant p : group.getParticipants()) {
            balance.put(p.getId(), BigDecimal.ZERO);
            nameById.put(p.getId(), p.getName());
        }

        BigDecimal totalExpenses = BigDecimal.ZERO;

        for (Expense expense : expenses) {
            totalExpenses = totalExpenses.add(expense.getAmount());

            List<ExpenseParticipant> beneficiaries = expense.getBeneficiaries();
            if (beneficiaries.isEmpty()) continue;

            BigDecimal share = expense.getAmount()
                    .divide(BigDecimal.valueOf(beneficiaries.size()), 4, RoundingMode.HALF_UP);

            Long payerId = expense.getPaidBy().getId();
            balance.merge(payerId, expense.getAmount(), BigDecimal::add);

            for (ExpenseParticipant ep : beneficiaries) {
                Long beneficiaryId = ep.getParticipant().getId();
                balance.merge(beneficiaryId, share.negate(), BigDecimal::add);
            }
        }

        int pct = serviceChargeCalculator.getServiceChargePct();
        BigDecimal serviceChargeAmount = totalExpenses
                .multiply(BigDecimal.valueOf(pct))
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
        BigDecimal grandTotal = totalExpenses.add(serviceChargeAmount);

        normalizeToCents(balance);
        List<SettlementResponse.DebtEntry> settlements = computeSettlements(balance, nameById);

        return new SettlementResponse(
                group.getId(),
                group.getName(),
                totalExpenses.setScale(2, RoundingMode.HALF_UP),
                pct,
                serviceChargeAmount.setScale(2, RoundingMode.HALF_UP),
                grandTotal.setScale(2, RoundingMode.HALF_UP),
                settlements
        );
    }

    /**
     * Rounds every balance to cents, then absorbs the rounding residual so the
     * balances sum to exactly zero and the settlement payments reconcile to the cent.
     * The residual is charged to a participant on the opposite side of the residual's
     * sign (a debtor when the rounded total is positive), the largest one by magnitude.
     */
    void normalizeToCents(Map<Long, BigDecimal> balance) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : balance.entrySet()) {
            BigDecimal rounded = entry.getValue().setScale(2, RoundingMode.HALF_UP);
            entry.setValue(rounded);
            sum = sum.add(rounded);
        }
        if (sum.signum() == 0) return;

        int wantedSign = -sum.signum();
        Long targetId = null;
        BigDecimal target = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : balance.entrySet()) {
            BigDecimal v = entry.getValue();
            if (v.signum() == wantedSign && (targetId == null || v.abs().compareTo(target.abs()) > 0)) {
                targetId = entry.getKey();
                target = v;
            }
        }
        if (targetId == null) {
            // Fallback: no participant on the opposite side; adjust the largest balance overall.
            for (Map.Entry<Long, BigDecimal> entry : balance.entrySet()) {
                if (targetId == null || entry.getValue().abs().compareTo(target.abs()) > 0) {
                    targetId = entry.getKey();
                    target = entry.getValue();
                }
            }
        }
        balance.put(targetId, target.subtract(sum));
    }

    List<SettlementResponse.DebtEntry> computeSettlements(Map<Long, BigDecimal> balance, Map<Long, String> nameById) {
        List<long[]> creditors = new ArrayList<>();
        List<long[]> debtors = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : balance.entrySet()) {
            int cmp = entry.getValue().compareTo(BigDecimal.ZERO);
            if (cmp > 0) {
                creditors.add(new long[]{entry.getKey()});
            } else if (cmp < 0) {
                debtors.add(new long[]{entry.getKey()});
            }
        }

        Map<Long, BigDecimal> mutableBalance = new HashMap<>(balance);
        List<SettlementResponse.DebtEntry> result = new ArrayList<>();

        int i = 0, j = 0;
        List<Long> creditorIds = new ArrayList<>();
        List<Long> debtorIds = new ArrayList<>();
        for (long[] c : creditors) creditorIds.add(c[0]);
        for (long[] d : debtors) debtorIds.add(d[0]);

        while (i < creditorIds.size() && j < debtorIds.size()) {
            Long creditorId = creditorIds.get(i);
            Long debtorId = debtorIds.get(j);

            BigDecimal credit = mutableBalance.get(creditorId);
            BigDecimal debt = mutableBalance.get(debtorId).abs();

            BigDecimal payment = credit.min(debt);

            if (payment.compareTo(BigDecimal.ZERO) > 0) {
                result.add(new SettlementResponse.DebtEntry(
                        nameById.get(debtorId),
                        nameById.get(creditorId),
                        payment.setScale(2, RoundingMode.HALF_UP)
                ));
            }

            mutableBalance.put(creditorId, credit.subtract(payment));
            mutableBalance.put(debtorId, mutableBalance.get(debtorId).add(payment));

            if (mutableBalance.get(creditorId).compareTo(BigDecimal.ZERO) == 0) i++;
            if (mutableBalance.get(debtorId).compareTo(BigDecimal.ZERO) == 0) j++;
        }

        return result;
    }
}
