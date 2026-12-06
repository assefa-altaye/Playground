-- Report 2: Transactions of an account in a period
-- params: account:s from:s to:s
SELECT transaction_id AS Transaction_ID,
       transaction_date AS `Date`,
       transaction_type AS Type,
       amount AS Amount
FROM bank_transaction
WHERE account_number = ?
  AND DATE(transaction_date) BETWEEN ? AND ?
ORDER BY transaction_date, transaction_id
