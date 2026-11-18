package com.farid.alloexpense.service;

import com.farid.alloexpense.dto.SettlementResponse;
import com.farid.alloexpense.model.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SettlementRoundingTest {

    private final ServiceChargeCalculator calculator = mock(ServiceChargeCalculator.class);
    private final SettlementService settlementService = new SettlementService(calculator);

    private final Group group = new Group();
    private final Participant alice = participant(1L, "A");
    private final Participant bob = participant(2L, "B");
    private final Participant charlie = participant(3L, "C");

    SettlementRoundingTest() {
        when(calculator.getServiceChargePct()).thenReturn(0);
        group.setId(1L);
        group.setName("Rounding");
        group.setParticipants(List.of(alice, bob, charlie));
    }

    @Test
    void splitThatDoesNotDivideEvenly_settlementsReconcileToTheCent() {
        // 100 split three ways: 33.3333 each. Payments must still add up to 66.67 owed to A.
        Expense expense = expense(1L, new BigDecimal("100"), alice, List.of(alice, bob, charlie));

        SettlementResponse response = settlementService.calculate(group, List.of(expense));

        BigDecimal received = response.getSettlements().stream()
                .filter(e -> e.getTo().equals("A"))
                .map(SettlementResponse.DebtEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("66.67"), received);
        assertEquals(2, response.getSettlements().size());
    }

    @Test
    void normalizeToCents_balancesSumToZero() {
        Map<Long, BigDecimal> balance = new HashMap<>();
        balance.put(1L, new BigDecimal("66.6667"));
        balance.put(2L, new BigDecimal("-33.3333"));
        balance.put(3L, new BigDecimal("-33.3333"));

        settlementService.normalizeToCents(balance);

        BigDecimal sum = balance.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, sum.compareTo(BigDecimal.ZERO));
        balance.values().forEach(v -> assertEquals(2, v.scale()));
    }

    private Expense expense(Long id, BigDecimal amount, Participant payer, List<Participant> beneficiaries) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setDescription("exp" + id);
        expense.setAmount(amount);
        expense.setPaidBy(payer);
        expense.setGroup(group);
        List<ExpenseParticipant> eps = new ArrayList<>();
        for (Participant p : beneficiaries) {
            ExpenseParticipant ep = new ExpenseParticipant();
            ep.setExpense(expense);
            ep.setParticipant(p);
            eps.add(ep);
        }
        expense.setBeneficiaries(eps);
        return expense;
    }

    private static Participant participant(Long id, String name) {
        Participant p = new Participant();
        p.setId(id);
        p.setName(name);
        return p;
    }
}
