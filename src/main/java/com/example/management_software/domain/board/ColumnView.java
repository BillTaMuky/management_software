package com.example.management_software.domain.board;

import java.util.List;

public record ColumnView(Long statusId, String name, Integer wipLimit, CardStyle category, List<TaskCardView> cards) {

    public int count() {
        return cards.size();
    }

    public boolean full() {
        return wipLimit != null && cards.size() >= wipLimit;
    }
}
