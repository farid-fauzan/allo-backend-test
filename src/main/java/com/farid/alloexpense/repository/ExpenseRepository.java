package com.farid.alloexpense.repository;

import com.farid.alloexpense.model.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    @Query("SELECT e FROM Expense e LEFT JOIN FETCH e.beneficiaries b LEFT JOIN FETCH b.participant LEFT JOIN FETCH e.paidBy WHERE e.group.id = :groupId")
    List<Expense> findByGroupIdWithDetails(@Param("groupId") Long groupId);
}
