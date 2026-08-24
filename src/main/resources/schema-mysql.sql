-- Run this once against your MySQL instance (RDS or local) before starting the app in prod profile.
-- Matches the Expense entity exactly since prod uses hibernate.ddl-auto=validate (safer than auto-update in prod).

CREATE DATABASE IF NOT EXISTS expensedb;
USE expensedb;

CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    category VARCHAR(30) NOT NULL,
    expense_date DATE NOT NULL,
    notes VARCHAR(255)
);

CREATE INDEX idx_expenses_category ON expenses(category);
CREATE INDEX idx_expenses_date ON expenses(expense_date);
