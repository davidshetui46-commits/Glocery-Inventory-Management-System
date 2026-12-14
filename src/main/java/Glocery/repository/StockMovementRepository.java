package Glocery.repository;

import Glocery.model.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findTop20ByOrderByMovementDateDesc();
    List<StockMovement> findAllByOrderByMovementDateDesc();
    boolean existsByProductId(Long productId);
}
