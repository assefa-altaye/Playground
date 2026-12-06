-- Drop-down list: value, text
SELECT customer_id, CONCAT(first_name, ' ', last_name)
FROM customer ORDER BY last_name, first_name
