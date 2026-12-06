SELECT customer_id AS ID,
       CONCAT(first_name, ' ', last_name) AS Name,
       email AS Email,
       phone AS Phone,
       address AS Address,
       date_of_birth AS Date_of_Birth
FROM customer
ORDER BY customer_id
