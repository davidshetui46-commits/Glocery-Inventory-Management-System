package Glocery.services;

import Glocery.model.Product;
import Glocery.model.StockBatch;
import Glocery.model.StockMovement;
import Glocery.repository.ProductRepository;
import Glocery.repository.StockBatchRepository;
import Glocery.repository.StockMovementRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class InventoryReportService {

    public static final int LOW_STOCK_THRESHOLD = 10;

    private final ProductRepository productRepository;
    private final StockBatchRepository stockBatchRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SettingsService settingsService;

    public InventoryReportService(ProductRepository productRepository,
                                  StockBatchRepository stockBatchRepository,
                                  StockMovementRepository stockMovementRepository,
                                  SettingsService settingsService) {
        this.productRepository = productRepository;
        this.stockBatchRepository = stockBatchRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.settingsService = settingsService;
    }

    public List<Product> getAvailableStock() {
        return productRepository.findAllByOrderByNameAsc();
    }

    public List<Product> getLowStockProducts() {
        return productRepository.findLowStockProducts(settingsService.getSettings().getLowStockThreshold());
    }

    public List<StockBatch> getExpiredBatches() {
        return stockBatchRepository
                .findByExpirationDateBeforeAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(LocalDate.now(), 0);
    }

    public List<StockBatch> getNearExpiryBatches() {
        LocalDate today = LocalDate.now();
        return stockBatchRepository.findByExpirationDateBetweenAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
                today, today.plusDays(settingsService.getSettings().getExpiringSoonDays()), 0);
    }

    public List<StockMovement> getStockMovements() {
        return stockMovementRepository.findAllByOrderByMovementDateDesc();
    }

    public long getTotalProducts() {
        return productRepository.count();
    }

    public long getTotalUnits() {
        Long units = productRepository.sumStockUnits();
        return units == null ? 0 : units;
    }

    public BigDecimal getStockCostValue() {
        BigDecimal value = stockBatchRepository.sumStockCostValue();
        return value == null ? BigDecimal.ZERO : value;
    }

    public BigDecimal getStockSellingValue() {
        BigDecimal value = productRepository.sumStockSellingValue();
        return value == null ? BigDecimal.ZERO : value;
    }

    public long getLowStockCount() {
        return getLowStockProducts().size();
    }

    public long getExpiredCount() {
        return stockBatchRepository.countByExpirationDateBeforeAndQuantityRemainingGreaterThan(LocalDate.now(), 0);
    }

    public long getNearExpiryCount() {
        LocalDate today = LocalDate.now();
        return stockBatchRepository.countByExpirationDateBetweenAndQuantityRemainingGreaterThan(
                today, today.plusDays(settingsService.getSettings().getExpiringSoonDays()), 0);
    }

    public long getReceiveCount() {
        return stockMovementRepository.findAllByOrderByMovementDateDesc().stream()
                .filter(m -> "RECEIVE".equalsIgnoreCase(m.getType()))
                .count();
    }

    public long getSaleCount() {
        return stockMovementRepository.findAllByOrderByMovementDateDesc().stream()
                .filter(m -> "SALE".equalsIgnoreCase(m.getType()))
                .count();
    }
}
