package com.darshan.expensetracker.repository;

import com.darshan.expensetracker.model.Expense;
import com.darshan.expensetracker.model.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByCategory(ExpenseCategory category);

    List<Expense> findByExpenseDateBetween(LocalDate start, LocalDate end);

    @Query("SELECT e.category AS category, SUM(e.amount) AS totalAmount, COUNT(e) AS count " +
           "FROM Expense e GROUP BY e.category")
    List<Object[]> aggregateByCategory();
}
