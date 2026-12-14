package Glocery.repository;

import Glocery.model.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SaleRepository extends JpaRepository<Sale, Long> {

    List<Sale> findAllByOrderBySoldAtDesc();

    boolean existsByProductId(Long productId);

    @Query("select sum(s.totalPrice) from Sale s")
    BigDecimal sumTotalRevenue();

    @Query("select sum(s.quantity) from Sale s")
    Long sumUnitsSold();

    long countBySoldAtGreaterThanEqual(LocalDateTime start);

    @Query("select sum(s.totalPrice) from Sale s where s.soldAt >= :start")
    BigDecimal sumRevenueSince(LocalDateTime start);

    @Query(value = "SELECT DATE_FORMAT(sold_at, '%Y-%m-%d') AS period, COUNT(*) AS orders, "
            + "CAST(COALESCE(SUM(quantity),0) AS SIGNED) AS units, "
            + "CAST(COALESCE(SUM(total_price),0) AS DECIMAL(14,2)) AS revenue "
            + "FROM sales GROUP BY DATE_FORMAT(sold_at, '%Y-%m-%d') ORDER BY MIN(sold_at) DESC",
            nativeQuery = true)
    List<PeriodSales> getDailyReport();

    @Query(value = "SELECT DATE_FORMAT(sold_at, '%x-W%v') AS period, COUNT(*) AS orders, "
            + "CAST(COALESCE(SUM(quantity),0) AS SIGNED) AS units, "
            + "CAST(COALESCE(SUM(total_price),0) AS DECIMAL(14,2)) AS revenue "
            + "FROM sales GROUP BY DATE_FORMAT(sold_at, '%x-W%v') ORDER BY MIN(sold_at) DESC",
            nativeQuery = true)
    List<PeriodSales> getWeeklyReport();

    @Query(value = "SELECT DATE_FORMAT(sold_at, '%Y-%m') AS period, COUNT(*) AS orders, "
            + "CAST(COALESCE(SUM(quantity),0) AS SIGNED) AS units, "
            + "CAST(COALESCE(SUM(total_price),0) AS DECIMAL(14,2)) AS revenue "
            + "FROM sales GROUP BY DATE_FORMAT(sold_at, '%Y-%m') ORDER BY MIN(sold_at) DESC",
            nativeQuery = true)
    List<PeriodSales> getMonthlyReport();

    @Query(value = "SELECT p.name AS productName, p.sku AS sku, "
            + "CAST(COALESCE(SUM(s.quantity),0) AS SIGNED) AS units, "
            + "CAST(COALESCE(SUM(s.total_price),0) AS DECIMAL(14,2)) AS revenue "
            + "FROM sales s JOIN products p ON p.id = s.product_id "
            + "GROUP BY s.product_id, p.name, p.sku ORDER BY units DESC",
            nativeQuery = true)
    List<BestSelling> getBestSellingProducts();

    interface PeriodSales {
        String getPeriod();
        Long getOrders();
        Long getUnits();
        BigDecimal getRevenue();
    }

    interface BestSelling {
        String getProductName();
        String getSku();
        Long getUnits();
        BigDecimal getRevenue();
    }
}
