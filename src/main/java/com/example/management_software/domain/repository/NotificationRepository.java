package com.example.management_software.domain.repository;

import com.example.management_software.domain.model.Notification;
import com.example.management_software.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("select n from Notification n left join fetch n.task where n.recipient = :user order by n.createdAt desc limit 100")
    List<Notification> findRecent(@Param("user") User user);

    long countByRecipientAndReadFalse(User recipient);

    @Modifying
    @Query("update Notification n set n.read = true where n.recipient = :user and n.read = false")
    int markAllRead(@Param("user") User user);
}
