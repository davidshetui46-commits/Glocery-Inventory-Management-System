package Glocery.repository;

import Glocery.model.StockBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {

    List<StockBatch> findAllByOrderByReceivedAtDesc();

    boolean existsByProductId(Long productId);

    boolean existsBySupplierId(Long supplierId);

    List<StockBatch> findByExpirationDateBeforeAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
            LocalDate date, Integer quantity);

    List<StockBatch> findByExpirationDateBetweenAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
            LocalDate start, LocalDate end, Integer quantity);

    long countByExpirationDateBeforeAndQuantityRemainingGreaterThan(LocalDate date, Integer quantity);

    long countByExpirationDateBetweenAndQuantityRemainingGreaterThan(
            LocalDate start, LocalDate end, Integer quantity);

    @Query("select b from StockBatch b where b.product.id = :productId and b.quantityRemaining > 0 "
            + "order by case when b.expirationDate is null then 1 else 0 end, "
            + "b.expirationDate asc, b.receivedAt asc")
    List<StockBatch> findAvailableForFefo(@Param("productId") Long productId);

    @Query("select sum(b.quantityRemaining * b.purchasePrice) from StockBatch b")
    BigDecimal sumStockCostValue();
}
