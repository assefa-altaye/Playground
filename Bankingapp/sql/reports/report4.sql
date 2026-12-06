-- Report 4: Approved loans of a customer in a branch
-- params: branch:i customer:i customer:i
SELECT CONCAT(c.first_name, ' ', c.last_name) AS Customer,
       l.loan_amount AS Loan_Amount,
       l.interest_rate AS Interest_Rate,
       l.outstanding_balance AS Outstanding_Balance
FROM loan l
JOIN customer c ON c.customer_id = l.customer_id
WHERE l.branch_id = ?
  AND l.status = 'Approved'
  AND (? = 0 OR l.customer_id = ?)
ORDER BY l.loan_id
