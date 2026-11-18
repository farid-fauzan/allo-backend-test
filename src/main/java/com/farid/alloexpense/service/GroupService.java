package com.farid.alloexpense.service;

import com.farid.alloexpense.dto.*;
import com.farid.alloexpense.model.*;
import com.farid.alloexpense.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupService {

    private final GroupRepository groupRepository;
    private final ParticipantRepository participantRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseParticipantRepository expenseParticipantRepository;
    private final SettlementService settlementService;

    public GroupService(GroupRepository groupRepository,
                        ParticipantRepository participantRepository,
                        ExpenseRepository expenseRepository,
                        ExpenseParticipantRepository expenseParticipantRepository,
                        SettlementService settlementService) {
        this.groupRepository = groupRepository;
        this.participantRepository = participantRepository;
        this.expenseRepository = expenseRepository;
        this.expenseParticipantRepository = expenseParticipantRepository;
        this.settlementService = settlementService;
    }

    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request) {
        Group group = new Group();
        group.setName(request.getName());
        group = groupRepository.save(group);

        Group finalGroup = group;
        List<Participant> participants = request.getParticipants().stream().map(name -> {
            Participant p = new Participant();
            p.setName(name);
            p.setGroup(finalGroup);
            return participantRepository.save(p);
        }).collect(Collectors.toList());

        List<GroupResponse.ParticipantResponse> participantResponses = participants.stream()
                .map(p -> new GroupResponse.ParticipantResponse(p.getId(), p.getName()))
                .collect(Collectors.toList());

        return new GroupResponse(group.getId(), group.getName(), participantResponses);
    }

    @Transactional
    public ExpenseResponse addExpense(Long groupId, AddExpenseRequest request) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        Participant payer = participantRepository.findById(request.getPaidByParticipantId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payer participant not found"));

        if (!payer.getGroup().getId().equals(groupId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payer does not belong to this group");
        }

        List<Long> beneficiaryIds = request.getBeneficiaryParticipantIds();
        if (new HashSet<>(beneficiaryIds).size() != beneficiaryIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Duplicate beneficiary participant IDs are not allowed");
        }

        Expense expense = new Expense();
        expense.setDescription(request.getDescription());
        expense.setAmount(request.getAmount());
        expense.setPaidBy(payer);
        expense.setGroup(group);
        expense = expenseRepository.save(expense);

        Expense finalExpense = expense;
        List<String> beneficiaryNames = request.getBeneficiaryParticipantIds().stream().map(pid -> {
            Participant beneficiary = participantRepository.findById(pid)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Beneficiary participant not found: " + pid));
            if (!beneficiary.getGroup().getId().equals(groupId)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Participant " + pid + " does not belong to this group");
            }
            ExpenseParticipant ep = new ExpenseParticipant();
            ep.setExpense(finalExpense);
            ep.setParticipant(beneficiary);
            expenseParticipantRepository.save(ep);
            return beneficiary.getName();
        }).collect(Collectors.toList());

        return new ExpenseResponse(expense.getId(), expense.getDescription(),
                expense.getAmount(), payer.getName(), beneficiaryNames);
    }

    @Transactional(readOnly = true)
    public SettlementResponse getSettlement(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found"));

        List<Expense> expenses = expenseRepository.findByGroupIdWithDetails(groupId);

        return settlementService.calculate(group, expenses);
    }
}
