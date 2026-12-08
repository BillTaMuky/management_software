package com.example.management_software.domain.board;

import com.example.management_software.domain.model.Priority;
import com.example.management_software.domain.model.StatusCategory;
import com.example.management_software.domain.model.TaskType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardStyleFactoryTest {

    @Test
    void poolDoesNotGrowWithNumberOfCards() {
        CardStyleFactory factory = new CardStyleFactory(new StyleCatalog());
        for (int i = 0; i < 500; i++) {
            factory.get(StyleKind.PRIORITY, Priority.values()[i % 3]);
            factory.get(StyleKind.TYPE, TaskType.values()[i % 3]);
            factory.get(StyleKind.CATEGORY, StatusCategory.values()[i % 4]);
        }
        assertTrue(factory.size() <= 10, "NFR6: у пулі " + factory.size() + " стилів");
    }

    @Test
    void sameValueGivesSameInstance() {
        CardStyleFactory factory = new CardStyleFactory(new StyleCatalog());
        assertSame(factory.get(StyleKind.PRIORITY, "HIGH"), factory.get(StyleKind.PRIORITY, Priority.HIGH));
    }
}
