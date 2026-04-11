package com.medflow.hospitalservice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskStaffCascadeConstraintInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!tasksTableExists()) {
                log.info("Skipping cascade constraint check: tasks table does not exist yet.");
                return;
            }

            String existingFk = findTaskStaffForeignKey();
            if (existingFk == null) {
                addCascadeForeignKey();
                log.info("Created cascade foreign key FK_tasks_staff on tasks.assigned_staff_id.");
                return;
            }

            String deleteRule = findDeleteRule(existingFk);
            if ("CASCADE".equalsIgnoreCase(deleteRule)) {
                log.info("Cascade foreign key already configured for tasks.assigned_staff_id.");
                return;
            }

            jdbcTemplate.execute("ALTER TABLE tasks DROP FOREIGN KEY `" + existingFk + "`");
            addCascadeForeignKey();
            log.info("Replaced foreign key {} with FK_tasks_staff (ON DELETE CASCADE).", existingFk);
        } catch (DataAccessException ex) {
            log.error("Failed to enforce cascade delete constraint for tasks.assigned_staff_id", ex);
        }
    }

    private boolean tasksTableExists() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tasks'",
                Integer.class);
        return count != null && count > 0;
    }

    private String findTaskStaffForeignKey() {
        return jdbcTemplate.query(
                "SELECT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE " +
                        "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'tasks' " +
                        "AND COLUMN_NAME = 'assigned_staff_id' AND REFERENCED_TABLE_NAME = 'staff' LIMIT 1",
                rs -> rs.next() ? rs.getString(1) : null);
    }

    private String findDeleteRule(String constraintName) {
        return jdbcTemplate.query(
                "SELECT DELETE_RULE FROM information_schema.REFERENTIAL_CONSTRAINTS " +
                        "WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'tasks' AND CONSTRAINT_NAME = ?",
                ps -> ps.setString(1, constraintName),
                rs -> rs.next() ? rs.getString(1) : null);
    }

    private void addCascadeForeignKey() {
        jdbcTemplate.execute(
                "ALTER TABLE tasks ADD CONSTRAINT FK_tasks_staff FOREIGN KEY (assigned_staff_id) REFERENCES staff(id) ON DELETE CASCADE");
    }
}
