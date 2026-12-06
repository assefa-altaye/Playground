-- Report 1: Accounts of a customer
-- params: customer:i
SELECT account_number AS Account_Number,
       account_type AS Account_Type,
       balance AS Balance
FROM account
WHERE customer_id = ?
ORDER BY account_number
