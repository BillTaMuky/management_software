package com.example.management_software.domain.model;

/**
 * Методологія планування проєкту. Від неї залежить, яка фабрика (Abstract Factory)
 * формує дошку, статуси й структуру планування при створенні проєкту або зміні методології.
 */
public enum Methodology {
    AGILE, KANBAN, RUP
}
