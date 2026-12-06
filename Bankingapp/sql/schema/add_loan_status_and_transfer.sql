-- Run once in MySQL Workbench, on "bank" database.
USE bank;

-- for Report 4 (approved loans)
ALTER TABLE loan ADD COLUMN status VARCHAR(20) DEFAULT 'Approved';
UPDATE loan SET status = 'Pending' WHERE loan_id = 6;

-- Optional: one transfer so the Transfer menu has something to show
INSERT INTO bank_transaction (account_number, branch_id, transaction_type, amount, transaction_date)
VALUES ('ACC1001', 1, 'Transfer', 500.00, '2025-03-10 10:00:00');
