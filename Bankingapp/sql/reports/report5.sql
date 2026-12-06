-- Report 5: Total deposits and withdrawals per branch
SELECT b.branch_name AS Branch_Name,
       COALESCE(SUM(CASE WHEN t.transaction_type = 'Deposit' THEN t.amount END), 0) AS Total_Deposits,
       COALESCE(SUM(CASE WHEN t.transaction_type = 'Withdrawal' THEN t.amount END), 0) AS Total_Withdrawals
FROM branch b
LEFT JOIN bank_transaction t ON t.branch_id = b.branch_id
GROUP BY b.branch_id, b.branch_name
ORDER BY b.branch_name
