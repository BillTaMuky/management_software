package com.example.management_software.service;

import com.example.management_software.domain.model.Iteration;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.Task;
import com.example.management_software.domain.model.TaskStatusHistory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
    Діаграма згоряння, обчислена з task_status_history: для кожного дня спринту - сума оцінок
    (або кількість, якщо оцінок немає) задач, що ще не були в категорії DONE наприкінці дня.
 */
public record Burndown(String unit, double total, List<LocalDate> days, String idealPoints, String actualPoints,
                       double remainingNow) {

    public static final int WIDTH = 640;
    public static final int HEIGHT = 220;
    private static final int PAD = 30;

    public static Burndown of(Iteration sprint, List<Task> tasks, List<TaskStatusHistory> history, LocalDate today) {
        boolean byHours = tasks.stream().anyMatch(t -> t.getEstimateHours() != null && t.getEstimateHours().signum() > 0);
        Map<Long, List<TaskStatusHistory>> byTask = history.stream()
                .collect(Collectors.groupingBy(h -> h.getTask().getId()));

        List<LocalDate> days = sprint.getStartDate().datesUntil(sprint.getEndDate().plusDays(1)).toList();
        double total = tasks.stream().mapToDouble(t -> weight(t, byHours)).sum();
        List<Double> remaining = new ArrayList<>();
        for (LocalDate d : days) {
            if (d.isAfter(today)) break;
            LocalDateTime endOfDay = d.plusDays(1).atStartOfDay();
            double left = 0;
            for (Task t : tasks) {
                if (!doneAt(byTask.getOrDefault(t.getId(), List.of()), endOfDay)) left += weight(t, byHours);
            }
            remaining.add(left);
        }

        int n = Math.max(days.size() - 1, 1);
        double max = Math.max(total, 1);
        String ideal = point(0, total, n, max) + " " + point(n, 0, n, max);
        StringBuilder actual = new StringBuilder();
        for (int i = 0; i < remaining.size(); i++) actual.append(point(i, remaining.get(i), n, max)).append(' ');
        double now = remaining.isEmpty() ? total : remaining.getLast();
        return new Burndown(byHours ? "год" : "задач", total, days, ideal, actual.toString().trim(), now);
    }

    private static double weight(Task t, boolean byHours) {
        if (!byHours) return 1;
        BigDecimal e = t.getEstimateHours();
        return e == null ? 0 : e.doubleValue();
    }

    private static boolean doneAt(List<TaskStatusHistory> records, LocalDateTime moment) {
        return records.stream()
                .filter(h -> h.getChangedAt().isBefore(moment))
                .max(Comparator.comparing(TaskStatusHistory::getChangedAt))
                .map(h -> h.getToStatus().getCategory() == StatusCategory.DONE)
                .orElse(false);
    }

    private static String point(int dayIndex, double value, int n, double max) {
        double x = PAD + (WIDTH - 2.0 * PAD) * dayIndex / n;
        double y = PAD + (HEIGHT - 2.0 * PAD) * (1 - value / max);
        return String.format(Locale.ROOT, "%.1f,%.1f", x, y);
    }

    public int width() {
        return WIDTH;
    }

    public int height() {
        return HEIGHT;
    }
}
