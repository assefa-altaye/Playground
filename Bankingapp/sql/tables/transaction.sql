SELECT t.transaction_id AS ID,
       t.account_number AS Account_Number,
       b.branch_name AS Branch,
       t.transaction_type AS Type,
       t.amount AS Amount,
       t.transaction_date AS `Date`
FROM bank_transaction t
JOIN branch b ON b.branch_id = t.branch_id
ORDER BY t.transaction_id
