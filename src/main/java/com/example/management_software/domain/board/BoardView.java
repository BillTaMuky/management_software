package com.example.management_software.domain.board;

import java.util.List;

public record BoardView(List<ColumnView> columns, String scope) {

    public int totalCards() {
        return columns.stream().mapToInt(ColumnView::count).sum();
    }
}
