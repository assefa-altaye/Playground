-- Report 3: Customers with a balance above an amount
-- params: min:d
SELECT CONCAT(c.first_name, ' ', c.last_name) AS Customer,
       a.account_number AS Account_Number,
       a.account_type AS Account_Type,
       a.balance AS Balance
FROM account a
JOIN customer c ON c.customer_id = a.customer_id
WHERE a.balance > ?
ORDER BY a.balance DESC
