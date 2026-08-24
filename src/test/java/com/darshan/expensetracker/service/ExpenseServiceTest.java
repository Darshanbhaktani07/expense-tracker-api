package com.darshan.expensetracker.service;

import com.darshan.expensetracker.dto.ExpenseRequest;
import com.darshan.expensetracker.dto.ExpenseResponse;
import com.darshan.expensetracker.exception.ExpenseNotFoundException;
import com.darshan.expensetracker.model.Expense;
import com.darshan.expensetracker.model.ExpenseCategory;
import com.darshan.expensetracker.repository.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseService expenseService;

    private Expense sampleExpense;

    @BeforeEach
    void setUp() {
        sampleExpense = Expense.builder()
                .id(1L)
                .title("Groceries")
                .amount(new BigDecimal("45.50"))
                .category(ExpenseCategory.FOOD)
                .expenseDate(LocalDate.of(2026, 8, 1))
                .notes("Weekly shopping")
                .build();
    }

    @Test
    void create_shouldSaveAndReturnExpenseResponse() {
        when(expenseRepository.save(any(Expense.class))).thenReturn(sampleExpense);

        ExpenseRequest request = new ExpenseRequest();
        request.setTitle("Groceries");
        request.setAmount(new BigDecimal("45.50"));
        request.setCategory(ExpenseCategory.FOOD);
        request.setExpenseDate(LocalDate.of(2026, 8, 1));
        request.setNotes("Weekly shopping");

        ExpenseResponse response = expenseService.create(request);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getTitle()).isEqualTo("Groceries");
        assertThat(response.getAmount()).isEqualByComparingTo("45.50");
    }

    @Test
    void getById_whenExpenseExists_shouldReturnIt() {
        when(expenseRepository.findById(1L)).thenReturn(Optional.of(sampleExpense));

        ExpenseResponse response = expenseService.getById(1L);

        assertThat(response.getCategory()).isEqualTo(ExpenseCategory.FOOD);
    }

    @Test
    void getById_whenExpenseMissing_shouldThrow() {
        when(expenseRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.getById(99L))
                .isInstanceOf(ExpenseNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void delete_whenExpenseMissing_shouldThrow() {
        when(expenseRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.delete(5L))
                .isInstanceOf(ExpenseNotFoundException.class);
    }
}
