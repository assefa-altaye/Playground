SELECT e.employee_id AS ID,
       CONCAT(e.first_name, ' ', e.last_name) AS Name,
       e.job_title AS Job_Title,
       b.branch_name AS Branch,
       e.email AS Email,
       e.phone AS Phone
FROM employee e
JOIN branch b ON b.branch_id = e.branch_id
ORDER BY e.employee_id
