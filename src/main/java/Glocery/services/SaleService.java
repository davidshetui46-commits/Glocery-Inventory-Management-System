package Glocery.services;

import Glocery.model.Product;
import Glocery.model.Sale;
import Glocery.model.StockBatch;
import Glocery.model.StockMovement;
import Glocery.repository.ProductRepository;
import Glocery.repository.SaleRepository;
import Glocery.repository.StockBatchRepository;
import Glocery.repository.StockMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SaleService {

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final StockBatchRepository stockBatchRepository;
    private final StockMovementRepository stockMovementRepository;
    private final NotificationService notificationService;

    public SaleService(SaleRepository saleRepository,
                       ProductRepository productRepository,
                       StockBatchRepository stockBatchRepository,
                       StockMovementRepository stockMovementRepository,
                       NotificationService notificationService) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.stockBatchRepository = stockBatchRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.notificationService = notificationService;
    }

    public List<Sale> getSales() {
        return saleRepository.findAllByOrderBySoldAtDesc();
    }

    public List<SaleRepository.PeriodSales> getDailyReport() {
        return saleRepository.getDailyReport();
    }

    public List<SaleRepository.PeriodSales> getWeeklyReport() {
        return saleRepository.getWeeklyReport();
    }

    public List<SaleRepository.PeriodSales> getMonthlyReport() {
        return saleRepository.getMonthlyReport();
    }

    public List<SaleRepository.BestSelling> getBestSellingProducts() {
        return saleRepository.getBestSellingProducts();
    }

    public List<Product> getProductsForSelect() {
        return productRepository.findAllByOrderByCreatedAtDesc();
    }

    public long getTotalSales() {
        return saleRepository.count();
    }

    public BigDecimal getTotalRevenue() {
        BigDecimal total = saleRepository.sumTotalRevenue();
        return total == null ? BigDecimal.ZERO : total;
    }

    public long getTotalUnitsSold() {
        Long units = saleRepository.sumUnitsSold();
        return units == null ? 0 : units;
    }

    public long getTodaySales() {
        return saleRepository.countBySoldAtGreaterThanEqual(LocalDate.now().atStartOfDay());
    }

    public BigDecimal getTodayRevenue() {
        BigDecimal total = saleRepository.sumRevenueSince(LocalDate.now().atStartOfDay());
        return total == null ? BigDecimal.ZERO : total;
    }

    @Transactional
    public Sale createSale(Long productId, Integer quantity, String paymentMethod, String note) {
        if (productId == null) {
            throw new IllegalArgumentException("Product is required");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than 0");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        int available = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        if (quantity > available) {
            throw new IllegalArgumentException("Not enough stock. Available: " + available);
        }

        BigDecimal unitPrice = product.getPrice();
        BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(quantity));
        String method = normalizePaymentMethod(paymentMethod);
        LocalDateTime now = LocalDateTime.now();

        consumeStockFefo(product.getId(), quantity);

        product.setStockQuantity(available - quantity);
        product.setUpdatedAt(now);
        productRepository.save(product);

        Sale sale = new Sale();
        sale.setSaleCode(generateSaleCode(product.getId()));
        sale.setProduct(product);
        sale.setQuantity(quantity);
        sale.setUnitPrice(unitPrice);
        sale.setTotalPrice(totalPrice);
        sale.setPaymentMethod(method);
        sale.setSoldAt(now);
        sale.setNote(note == null ? "" : note.trim());
        Sale saved = saleRepository.save(sale);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setType("SALE");
        movement.setQuantity(quantity);
        movement.setMovementDate(now);
        movement.setNote("Sale " + saved.getSaleCode());
        stockMovementRepository.save(movement);

        notificationService.notifySale(saved);
        notificationService.checkLowStock(product);

        return saved;
    }

    private void consumeStockFefo(Long productId, int quantity) {
        int remaining = quantity;
        List<StockBatch> batches = stockBatchRepository.findAvailableForFefo(productId);
        for (StockBatch batch : batches) {
            if (remaining <= 0) {
                break;
            }
            int batchRemaining = batch.getQuantityRemaining() == null ? 0 : batch.getQuantityRemaining();
            if (batchRemaining <= 0) {
                continue;
            }
            int take = Math.min(batchRemaining, remaining);
            batch.setQuantityRemaining(batchRemaining - take);
            stockBatchRepository.save(batch);
            remaining -= take;
        }
    }

    private String normalizePaymentMethod(String method) {
        if (method == null) {
            return "CASH";
        }
        String m = method.trim().toUpperCase();
        if (m.equals("CARD") || m.equals("MOBILE") || m.equals("CASH")) {
            return m;
        }
        return "CASH";
    }

    private String generateSaleCode(Long productId) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        return "SALE-" + productId + "-" + ts;
    }
}
