package com.example.management_software.domain.model;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.Hibernate;

/**
 * Спільний предок для всіх сутностей з простим ключем id (BIGINT GENERATED ALWAYS AS IDENTITY).
 * Ключ видає база під час вставки, тому до збереження id дорівнює null.
 * Дві сутності рівні, лише якщо це той самий збережений рядок таблиці; Hibernate.getClass
 * потрібен, щоб lazy-проксі порівнювався з реальним об'єктом коректно.
 */
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public boolean isNew() {
        return id == null;
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || Hibernate.getClass(this) != Hibernate.getClass(o)) return false;
        Long otherId = ((BaseEntity) o).getId();
        return id != null && id.equals(otherId);
    }

    @Override
    public final int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
