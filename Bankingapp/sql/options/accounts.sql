-- Drop-down list: value, text
SELECT a.account_number, CONCAT(a.account_number, ' - ', c.first_name, ' ', c.last_name)
FROM account a JOIN customer c ON c.customer_id = a.customer_id
ORDER BY a.account_number
