package com.example.management_software.domain.model;

/**
 * Роль користувача в конкретному проєкті. Одна людина в різних проєктах може мати різні ролі,
 * тому роль зберігається в ProjectMember, а не в User.
 */
public enum MemberRole {
    MANAGER, DEVELOPER, TESTER, OBSERVER
}
