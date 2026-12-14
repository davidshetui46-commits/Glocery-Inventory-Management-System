package Glocery.repository;

import Glocery.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByOrderByCreatedAtDesc();
    List<Product> findByNameContainingIgnoreCaseOrSkuContainingIgnoreCaseOrBarcodeContainingIgnoreCaseOrderByCreatedAtDesc(
            String name, String sku, String barcode);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    long countByStatusIgnoreCase(String status);
    long countByCategoryId(Long categoryId);

    List<Product> findAllByOrderByNameAsc();

    @Query("select p from Product p where p.stockQuantity is null or p.stockQuantity <= :threshold "
            + "order by p.stockQuantity asc, p.name asc")
    List<Product> findLowStockProducts(@Param("threshold") int threshold);

    @Query("select sum(p.stockQuantity) from Product p")
    Long sumStockUnits();

    @Query("select sum(p.stockQuantity * p.price) from Product p")
    BigDecimal sumStockSellingValue();
}
