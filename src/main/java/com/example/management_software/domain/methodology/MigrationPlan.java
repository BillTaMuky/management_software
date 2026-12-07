package com.example.management_software.domain.methodology;

import java.util.List;

public record MigrationPlan(int movedTasks,
                            List<String> archivedColumns,
                            List<String> newColumns,
                            int archivedIterations,
                            int restoredIterations,
                            int createdIterations) {
}
