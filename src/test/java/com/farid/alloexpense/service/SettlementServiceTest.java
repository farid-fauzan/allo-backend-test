package com.farid.alloexpense.service;

import com.farid.alloexpense.dto.SettlementResponse;
import com.farid.alloexpense.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SettlementServiceTest {

    private SettlementService settlementService;
    private ServiceChargeCalculator calculator;

    private Participant alice;
    private Participant bob;
    private Participant charlie;
    private Group group;

    @BeforeEach
    void setUp() {
        calculator = mock(ServiceChargeCalculator.class);
        when(calculator.getServiceChargePct()).thenReturn(8);
        settlementService = new SettlementService(calculator);

        group = new Group();
        group.setId(1L);
        group.setName("Test Group");

        alice = new Participant();
        alice.setId(1L);
        alice.setName("Alice");
        alice.setGroup(group);

        bob = new Participant();
        bob.setId(2L);
        bob.setName("Bob");
        bob.setGroup(group);

        charlie = new Participant();
        charlie.setId(3L);
        charlie.setName("Charlie");
        charlie.setGroup(group);

        group.setParticipants(List.of(alice, bob, charlie));
    }

    @Test
    void equalSplitThreeWay_alicePaid() {
        Expense expense = buildExpense(1L, "Dinner", new BigDecimal("300000"), alice,
                List.of(alice, bob, charlie));

        SettlementResponse response = settlementService.calculate(group, List.of(expense));

        assertEquals(new BigDecimal("300000.00"), response.getTotalExpenses());
        assertEquals(8, response.getServiceChargePct());

        List<SettlementResponse.DebtEntry> settlements = response.getSettlements();
        assertEquals(2, settlements.size());

        settlements.forEach(entry -> {
            assertEquals("Alice", entry.getTo());
            assertEquals(new BigDecimal("100000.00"), entry.getAmount());
        });

        Set<String> debtors = new HashSet<>();
        settlements.forEach(e -> debtors.add(e.getFrom()));
        assertTrue(debtors.contains("Bob"));
        assertTrue(debtors.contains("Charlie"));
    }

    @Test
    void multipleExpenses_netBalanceIsCorrect() {
        Expense e1 = buildExpense(1L, "Lunch", new BigDecimal("200000"), alice, List.of(alice, bob));
        Expense e2 = buildExpense(2L, "Transport", new BigDecimal("100000"), bob, List.of(alice, bob));

        SettlementResponse response = settlementService.calculate(group, List.of(e1, e2));

        // Alice paid 200k for 2 people -> Bob owes Alice 100k
        // Bob paid 100k for 2 people -> Alice owes Bob 50k
        // Net: Bob owes Alice 50k
        assertEquals(new BigDecimal("300000.00"), response.getTotalExpenses());
        assertEquals(1, response.getSettlements().size());
        assertEquals("Bob", response.getSettlements().get(0).getFrom());
        assertEquals("Alice", response.getSettlements().get(0).getTo());
        assertEquals(new BigDecimal("50000.00"), response.getSettlements().get(0).getAmount());
    }

    @Test
    void serviceChargeCalculatedCorrectly() {
        Expense expense = buildExpense(1L, "Hotel", new BigDecimal("1000000"), alice, List.of(alice, bob));

        SettlementResponse response = settlementService.calculate(group, List.of(expense));

        assertEquals(new BigDecimal("80000.00"), response.getServiceChargeAmount());
        assertEquals(new BigDecimal("1080000.00"), response.getGrandTotal());
    }

    @Test
    void noExpenses_emptySettlement() {
        SettlementResponse response = settlementService.calculate(group, Collections.emptyList());

        assertEquals(BigDecimal.ZERO.setScale(2), response.getTotalExpenses());
        assertTrue(response.getSettlements().isEmpty());
    }

    @Test
    void computeSettlements_directMapping() {
        Map<Long, BigDecimal> balance = new LinkedHashMap<>();
        balance.put(1L, new BigDecimal("150000"));
        balance.put(2L, new BigDecimal("-100000"));
        balance.put(3L, new BigDecimal("-50000"));

        Map<Long, String> names = Map.of(1L, "Alice", 2L, "Bob", 3L, "Charlie");

        List<SettlementResponse.DebtEntry> result = settlementService.computeSettlements(balance, names);

        assertEquals(2, result.size());
        BigDecimal totalPaid = result.stream()
                .map(SettlementResponse.DebtEntry::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("150000.00"), totalPaid);
    }

    private Expense buildExpense(Long id, String description, BigDecimal amount,
                                  Participant payer, List<Participant> beneficiaries) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setDescription(description);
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
}
