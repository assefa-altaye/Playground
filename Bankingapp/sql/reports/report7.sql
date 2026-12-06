-- Report 7: Customers with multiple accounts or accounts and loans
SELECT Customer, Num_Accounts, Num_Loans,
       CASE WHEN Num_Accounts > 1 AND Num_Loans > 0 THEN 'Multiple accounts and a loan'
            WHEN Num_Accounts > 1 THEN 'Multiple accounts'
            ELSE 'Account and loan' END AS Reason
FROM (
    SELECT CONCAT(c.first_name, ' ', c.last_name) AS Customer,
           (SELECT COUNT(*) FROM account a WHERE a.customer_id = c.customer_id) AS Num_Accounts,
           (SELECT COUNT(*) FROM loan l WHERE l.customer_id = c.customer_id) AS Num_Loans
    FROM customer c
) x
WHERE Num_Accounts > 1 OR (Num_Accounts > 0 AND Num_Loans > 0)
ORDER BY Customer
