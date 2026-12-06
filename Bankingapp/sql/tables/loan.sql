SELECT l.loan_id AS Loan_ID,
       CONCAT(c.first_name, ' ', c.last_name) AS Customer,
       b.branch_name AS Branch,
       l.loan_amount AS Loan_Amount,
       l.interest_rate AS Interest_Rate,
       l.outstanding_balance AS Outstanding_Balance,
       l.application_date AS Application_Date,
       l.status AS Status
FROM loan l
JOIN customer c ON c.customer_id = l.customer_id
JOIN branch b ON b.branch_id = l.branch_id
ORDER BY l.loan_id
