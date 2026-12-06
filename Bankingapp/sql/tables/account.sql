SELECT a.account_number AS Account_Number,
       a.account_type AS Type,
       CONCAT(c.first_name, ' ', c.last_name) AS Customer,
       b.branch_name AS Branch,
       a.balance AS Balance,
       a.opening_date AS Opening_Date,
       a.status AS Status
FROM account a
JOIN customer c ON c.customer_id = a.customer_id
JOIN branch b ON b.branch_id = a.branch_id
ORDER BY a.account_number
