package com.moneyfox.expense;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository
    extends JpaRepository<Expense, Long> {

  List<Expense> findAllByUser_IdOrderByCreatedAtDesc(
      Long userId);

  List<Expense> findAllByUser_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
      Long userId,
      LocalDateTime start,
      LocalDateTime end);

  Optional<Expense> findByIdAndUser_Id(
      Long id,
      Long userId);
}