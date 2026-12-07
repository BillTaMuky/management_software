package com.example.management_software.domain.board;

import java.time.LocalDate;

public record TaskCardView(Long id,
                           String title,
                           String assignees,
                           int position,
                           LocalDate dueDate,
                           String iteration,
                           CardStyle priority,
                           CardStyle type) {
}
