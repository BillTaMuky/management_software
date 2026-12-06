package com.example.management_software.domain.model;

/**
 * Як задача пов'язана з версією: помилку знайдено в ній, виправлено в ній, або задача просто входить до релізу.
 */
public enum VersionRelation {
    FOUND_IN, FIXED_IN, INCLUDED_IN
}
