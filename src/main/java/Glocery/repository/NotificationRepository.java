package Glocery.repository;

import Glocery.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByReference(String reference);

    Optional<Notification> findByReference(String reference);

    List<Notification> findAllByOrderByCreatedAtDesc();

    List<Notification> findTop100ByOrderByCreatedAtDesc();

    List<Notification> findByReadFalse();

    long countByReadFalse();
}
