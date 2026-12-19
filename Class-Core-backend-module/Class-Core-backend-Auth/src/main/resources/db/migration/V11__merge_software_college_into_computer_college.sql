SET @computer_department_id = (
    SELECT id FROM department_dictionary WHERE name = '计算机学院' LIMIT 1
);
SET @software_department_id = (
    SELECT id FROM department_dictionary WHERE name = '软件学院' LIMIT 1
);

SET FOREIGN_KEY_CHECKS = 0;

UPDATE major_dictionary
SET department_id = @computer_department_id
WHERE department_id = @software_department_id
  AND @computer_department_id IS NOT NULL
  AND @software_department_id IS NOT NULL;

UPDATE sys_user
SET department_id = @computer_department_id,
    department = '计算机学院'
WHERE department_id = @software_department_id
  AND @computer_department_id IS NOT NULL
  AND @software_department_id IS NOT NULL;

UPDATE course
SET department_id = @computer_department_id
WHERE department_id = @software_department_id
  AND @computer_department_id IS NOT NULL
  AND @software_department_id IS NOT NULL;

DELETE FROM department_dictionary
WHERE id = @software_department_id
  AND @computer_department_id IS NOT NULL;

SET FOREIGN_KEY_CHECKS = 1;
