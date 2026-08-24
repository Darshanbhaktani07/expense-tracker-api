package com.darshan.expensetracker.dto;

import com.darshan.expensetracker.model.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CategorySummary {
    private ExpenseCategory category;
    private BigDecimal totalAmount;
    private long count;
}
