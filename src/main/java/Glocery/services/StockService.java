package Glocery.services;

import Glocery.model.Product;
import Glocery.model.StockBatch;
import Glocery.model.StockMovement;
import Glocery.model.Supplier;
import Glocery.repository.ProductRepository;
import Glocery.repository.StockBatchRepository;
import Glocery.repository.StockMovementRepository;
import Glocery.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class StockService {

    private final StockBatchRepository stockBatchRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final NotificationService notificationService;

    public StockService(StockBatchRepository stockBatchRepository,
                        StockMovementRepository stockMovementRepository,
                        ProductRepository productRepository,
                        SupplierRepository supplierRepository,
                        NotificationService notificationService) {
        this.stockBatchRepository = stockBatchRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.productRepository = productRepository;
        this.supplierRepository = supplierRepository;
        this.notificationService = notificationService;
    }

    public List<StockBatch> getBatches() {
        return stockBatchRepository.findAllByOrderByReceivedAtDesc();
    }

    public List<StockMovement> getRecentMovements() {
        return stockMovementRepository.findTop20ByOrderByMovementDateDesc();
    }

    public List<Product> getProductsForSelect() {
        return productRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Supplier> getSuppliersForSelect() {
        return supplierRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public void receiveStock(Long productId, Long supplierId, Integer quantityReceived, String purchasePrice,
                             String note, LocalDate expirationDate) {
        if (productId == null) throw new IllegalArgumentException("Product is required");
        if (supplierId == null) throw new IllegalArgumentException("Supplier is required");
        if (quantityReceived == null || quantityReceived <= 0) throw new IllegalArgumentException("Quantity received must be greater than 0");
        if (expirationDate != null && expirationDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expiration date cannot be in the past");
        }

        BigDecimal price;
        try {
            price = new BigDecimal(purchasePrice == null ? "" : purchasePrice.trim());
        } catch (Exception e) {
            throw new IllegalArgumentException("Valid purchase price is required");
        }
        if (price.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Purchase price cannot be negative");

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new IllegalArgumentException("Supplier not found"));

        LocalDateTime now = LocalDateTime.now();
        StockBatch batch = new StockBatch();
        batch.setBatchCode(generateBatchCode(product.getId()));
        batch.setProduct(product);
        batch.setSupplier(supplier);
        batch.setQuantityReceived(quantityReceived);
        batch.setQuantityRemaining(quantityReceived);
        batch.setPurchasePrice(price);
        batch.setReceivedAt(now);
        batch.setExpirationDate(expirationDate);
        batch.setNote(note == null ? "" : note.trim());
        StockBatch savedBatch = stockBatchRepository.save(batch);

        int current = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        product.setStockQuantity(current + quantityReceived);
        product.setUpdatedAt(now);
        productRepository.save(product);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setBatch(savedBatch);
        movement.setType("RECEIVE");
        movement.setQuantity(quantityReceived);
        movement.setMovementDate(now);
        movement.setNote(note == null ? "" : note.trim());
        stockMovementRepository.save(movement);

        notificationService.checkExpiration(savedBatch);
    }

    public List<StockBatch> getExpiredBatches() {
        return stockBatchRepository.findByExpirationDateBeforeAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
                LocalDate.now(), 0);
    }

    public List<StockBatch> getExpiringSoonBatches() {
        LocalDate today = LocalDate.now();
        return stockBatchRepository.findByExpirationDateBetweenAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
                today, today.plusDays(StockBatch.EXPIRING_SOON_DAYS), 0);
    }

    public long getExpiredCount() {
        return stockBatchRepository.countByExpirationDateBeforeAndQuantityRemainingGreaterThan(LocalDate.now(), 0);
    }

    public long getExpiringSoonCount() {
        LocalDate today = LocalDate.now();
        return stockBatchRepository.countByExpirationDateBetweenAndQuantityRemainingGreaterThan(
                today, today.plusDays(StockBatch.EXPIRING_SOON_DAYS), 0);
    }

    public StockBatch getNextFefoBatch(Long productId) {
        List<StockBatch> available = stockBatchRepository.findAvailableForFefo(productId);
        return available.isEmpty() ? null : available.get(0);
    }

    public List<StockBatch> getFefoPicks() {
        List<StockBatch> picks = new ArrayList<>();
        for (Product p : productRepository.findAllByOrderByCreatedAtDesc()) {
            if (p.getStockQuantity() != null && p.getStockQuantity() > 0) {
                StockBatch next = getNextFefoBatch(p.getId());
                if (next != null) {
                    picks.add(next);
                }
            }
        }
        return picks;
    }

    public long getTotalBatches() {
        return stockBatchRepository.count();
    }

    public long getTotalStockUnits() {
        return productRepository.findAll().stream()
                .map(Product::getStockQuantity)
                .filter(q -> q != null)
                .mapToLong(Integer::longValue)
                .sum();
    }

    private String generateBatchCode(Long productId) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        return "BATCH-" + productId + "-" + ts;
    }
}
