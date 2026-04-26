package com.medflow.userservice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class StaffStatusEnumSchemaUpdater {

    private final JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void ensurePendingActivationValueExists() {
        try {
            String dbName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            if (dbName == null || dbName.isBlank()) {
                return;
            }

            String dataType = jdbcTemplate.queryForObject(
                    "SELECT DATA_TYPE FROM information_schema.columns WHERE table_schema = ? AND table_name = 'users' AND column_name = 'status'",
                    String.class,
                    dbName);

            if (dataType == null || !"enum".equalsIgnoreCase(dataType)) {
                return;
            }

            String columnType = jdbcTemplate.queryForObject(
                    "SELECT COLUMN_TYPE FROM information_schema.columns WHERE table_schema = ? AND table_name = 'users' AND column_name = 'status'",
                    String.class,
                    dbName);

            if (columnType == null || columnType.isBlank()) {
                return;
            }

            List<String> currentValues = parseEnumValues(columnType);
            if (currentValues.isEmpty() || currentValues.contains("PENDING_ACTIVATION")) {
                return;
            }

            Set<String> mergedValues = new LinkedHashSet<>(currentValues);
            mergedValues.add("PENDING_ACTIVATION");

            String enumSql = mergedValues.stream()
                    .map(value -> "'" + value.replace("'", "''") + "'")
                    .collect(Collectors.joining(","));

            String alterSql = "ALTER TABLE users MODIFY COLUMN status ENUM(" + enumSql + ") NOT NULL DEFAULT 'ACTIVE'";
            jdbcTemplate.execute(alterSql);
            log.info("Updated users.status enum to include PENDING_ACTIVATION");
        } catch (Exception ex) {
            log.warn("Could not update users.status enum automatically: {}", ex.getMessage());
        }
    }

    private List<String> parseEnumValues(String columnType) {
        if (!columnType.startsWith("enum(") || !columnType.endsWith(")")) {
            return List.of();
        }

        String body = columnType.substring(5, columnType.length() - 1);
        if (body.isBlank()) {
            return List.of();
        }

        return new ArrayList<>(Arrays.stream(body.split(","))
                .map(String::trim)
                .map(value -> value.replaceAll("^'|'$", ""))
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new)));
    }
}
