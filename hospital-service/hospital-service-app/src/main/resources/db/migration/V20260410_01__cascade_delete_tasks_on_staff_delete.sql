-- WARNING: This permanently deletes tasks when the assigned staff row is deleted.
-- Apply only when task history retention is not required.

SET @tasks_exists := (
	SELECT COUNT(*)
	FROM information_schema.TABLES t
	WHERE t.TABLE_SCHEMA = DATABASE()
	  AND t.TABLE_NAME = 'tasks'
);

SET @existing_fk := (
		SELECT kcu.CONSTRAINT_NAME
		FROM information_schema.KEY_COLUMN_USAGE kcu
		WHERE kcu.TABLE_SCHEMA = DATABASE()
			AND kcu.TABLE_NAME = 'tasks'
			AND kcu.COLUMN_NAME = 'assigned_staff_id'
			AND kcu.REFERENCED_TABLE_NAME = 'staff'
		LIMIT 1
);

SET @drop_fk_sql := IF(
	@tasks_exists > 0 AND @existing_fk IS NOT NULL,
		CONCAT('ALTER TABLE tasks DROP FOREIGN KEY ', @existing_fk),
		'SELECT 1'
);

PREPARE stmt_drop_fk FROM @drop_fk_sql;
EXECUTE stmt_drop_fk;
DEALLOCATE PREPARE stmt_drop_fk;

SET @add_fk_sql := IF(
	@tasks_exists > 0,
	'ALTER TABLE tasks ADD CONSTRAINT FK_tasks_staff FOREIGN KEY (assigned_staff_id) REFERENCES staff(id) ON DELETE CASCADE',
	'SELECT 1'
);

PREPARE stmt_add_fk FROM @add_fk_sql;
EXECUTE stmt_add_fk;
DEALLOCATE PREPARE stmt_add_fk;
