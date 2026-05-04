package com.farid.alloexpense.controller;

import com.farid.alloexpense.dto.*;
import com.farid.alloexpense.service.GroupService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/groups")
@Tag(name = "Groups", description = "Kelola grup pengeluaran bersama")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @Operation(summary = "Buat grup baru", description = "Membuat grup pengeluaran baru beserta daftar pesertanya")
    @PostMapping
    public ResponseEntity<GroupResponse> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.createGroup(request));
    }

    @Operation(summary = "Tambah pengeluaran", description = "Menambahkan pengeluaran ke grup: siapa yang bayar, berapa, dan untuk siapa")
    @PostMapping("/{groupId}/expenses")
    public ResponseEntity<ExpenseResponse> addExpense(
            @PathVariable Long groupId,
            @Valid @RequestBody AddExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(groupService.addExpense(groupId, request));
    }

    @Operation(summary = "Lihat ringkasan settlement", description = "Menampilkan siapa berutang kepada siapa beserta service charge")
    @GetMapping("/{groupId}/settlement")
    public ResponseEntity<SettlementResponse> getSettlement(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupService.getSettlement(groupId));
    }
}
