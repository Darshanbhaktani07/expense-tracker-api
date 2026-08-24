package com.darshan.expensetracker.service;

import com.darshan.expensetracker.dto.CategorySummary;
import com.darshan.expensetracker.dto.ExpenseRequest;
import com.darshan.expensetracker.dto.ExpenseResponse;
import com.darshan.expensetracker.exception.ExpenseNotFoundException;
import com.darshan.expensetracker.model.Expense;
import com.darshan.expensetracker.model.ExpenseCategory;
import com.darshan.expensetracker.repository.ExpenseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;

    public ExpenseResponse create(ExpenseRequest request) {
        Expense expense = Expense.builder()
                .title(request.getTitle())
                .amount(request.getAmount())
                .category(request.getCategory())
                .expenseDate(request.getExpenseDate())
                .notes(request.getNotes())
                .build();
        return toResponse(expenseRepository.save(expense));
    }

    public List<ExpenseResponse> getAll() {
        return expenseRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public ExpenseResponse getById(Long id) {
        return toResponse(findOrThrow(id));
    }

    public ExpenseResponse update(Long id, ExpenseRequest request) {
        Expense existing = findOrThrow(id);
        existing.setTitle(request.getTitle());
        existing.setAmount(request.getAmount());
        existing.setCategory(request.getCategory());
        existing.setExpenseDate(request.getExpenseDate());
        existing.setNotes(request.getNotes());
        return toResponse(expenseRepository.save(existing));
    }

    public void delete(Long id) {
        Expense existing = findOrThrow(id);
        expenseRepository.delete(existing);
    }

    public List<ExpenseResponse> getByCategory(ExpenseCategory category) {
        return expenseRepository.findByCategory(category).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ExpenseResponse> getByDateRange(LocalDate start, LocalDate end) {
        return expenseRepository.findByExpenseDateBetween(start, end).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<CategorySummary> getCategorySummary() {
        return expenseRepository.aggregateByCategory().stream()
                .map(row -> new CategorySummary(
                        (ExpenseCategory) row[0],
                        (BigDecimal) row[1],
                        (Long) row[2]))
                .toList();
    }

    private Expense findOrThrow(Long id) {
        return expenseRepository.findById(id)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    private ExpenseResponse toResponse(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .title(expense.getTitle())
                .amount(expense.getAmount())
                .category(expense.getCategory())
                .expenseDate(expense.getExpenseDate())
                .notes(expense.getNotes())
                .build();
    }
}
