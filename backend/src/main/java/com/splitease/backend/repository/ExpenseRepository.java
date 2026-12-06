package com.splitease.backend.repository;

import com.splitease.backend.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    Page<Expense> findByGroupIdOrderByExpenseDateDesc(Long groupId, Pageable pageable);
    List<Expense> findByGroupId(Long groupId); // used by the balance engine (Phase 3) - needs all, unpaginated
}
