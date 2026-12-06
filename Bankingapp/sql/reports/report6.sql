-- Report 6: Employees at a branch
-- params: branch:i
SELECT CONCAT(first_name, ' ', last_name) AS Employee_Name,
       job_title AS Job_Title,
       email AS Email,
       phone AS Phone
FROM employee
WHERE branch_id = ?
ORDER BY last_name, first_name
