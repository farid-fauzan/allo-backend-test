package com.farid.alloexpense.controller;

import com.farid.alloexpense.dto.*;
import com.farid.alloexpense.service.GroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(request));
    }

    @PostMapping("/{groupId}/expenses")
    public ResponseEntity<ExpenseResponse> addExpense(
            @PathVariable Long groupId,
            @Valid @RequestBody AddExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.addExpense(groupId, request));
    }

    @GetMapping("/{groupId}/settlement")
    public ResponseEntity<SettlementResponse> getSettlement(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupService.getSettlement(groupId));
    }
}
