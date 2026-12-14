package Glocery.services;

import Glocery.model.Notification;
import Glocery.model.Product;
import Glocery.model.Sale;
import Glocery.model.StockBatch;
import Glocery.model.User;
import Glocery.repository.NotificationRepository;
import Glocery.repository.ProductRepository;
import Glocery.repository.StockBatchRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    public static final int LOW_STOCK_THRESHOLD = 10;

    private final NotificationRepository notificationRepository;
    private final ProductRepository productRepository;
    private final StockBatchRepository stockBatchRepository;
    private final SettingsService settingsService;

    public NotificationService(NotificationRepository notificationRepository,
                               ProductRepository productRepository,
                               StockBatchRepository stockBatchRepository,
                               SettingsService settingsService) {
        this.notificationRepository = notificationRepository;
        this.productRepository = productRepository;
        this.stockBatchRepository = stockBatchRepository;
        this.settingsService = settingsService;
    }

    public void createOnce(String reference, String type, String title, String message, String link) {
        if (reference == null || notificationRepository.existsByReference(reference)) {
            return;
        }
        Notification notification = new Notification();
        notification.setReference(reference);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setLink(link);
        notification.setRead(false);
        notification.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(notification);
    }

    public void notifyRegistration(User user) {
        createOnce(
                "REG:" + user.getId(),
                "REGISTRATION",
                "New user registered",
                user.getFullName() + " (" + user.getUsername() + ") registered as " + user.getRole() + ".",
                "/users");
    }

    public void notifySale(Sale sale) {
        String amount = sale.getTotalPrice() == null ? "0.00"
                : sale.getTotalPrice().setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        createOnce(
                "SALE:" + sale.getSaleCode(),
                "SALE",
                "Sale completed",
                sale.getProduct().getName() + " x" + sale.getQuantity() + " for " + amount
                        + " (" + sale.getPaymentMethod() + ").",
                "/sales");
    }

    public void checkLowStock(Product product) {
        int threshold = settingsService.getSettings().getLowStockThreshold();
        int quantity = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        if (quantity <= threshold) {
            createOnce(
                    "LOW:" + product.getId(),
                    "LOW_STOCK",
                    "Low stock: " + product.getName(),
                    "Only " + quantity + " unit(s) left (threshold " + threshold + "). Reorder soon.",
                    "/inventory-reports");
        }
    }

    public void checkExpiration(StockBatch batch) {
        LocalDate expiry = batch.getExpirationDate();
        if (expiry == null) {
            return;
        }
        LocalDate today = LocalDate.now();
        if (expiry.isAfter(today.plusDays(settingsService.getSettings().getExpiringSoonDays()))) {
            return;
        }
        boolean expired = expiry.isBefore(today);
        int remaining = batch.getQuantityRemaining() == null ? 0 : batch.getQuantityRemaining();
        createOnce(
                "EXP:" + batch.getBatchCode(),
                "EXPIRATION",
                (expired ? "Expired batch: " : "Expiring soon: ") + batch.getProduct().getName(),
                "Batch " + batch.getBatchCode() + " expires on " + expiry
                        + " (" + remaining + " unit(s) remaining).",
                "/inventory-reports");
    }

    public void refreshSystemNotifications() {
        for (Product product : productRepository.findAll()) {
            checkLowStock(product);
        }
        LocalDate today = LocalDate.now();
        for (StockBatch batch : stockBatchRepository
                .findByExpirationDateBeforeAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(today, 0)) {
            checkExpiration(batch);
        }
        for (StockBatch batch : stockBatchRepository
                .findByExpirationDateBetweenAndQuantityRemainingGreaterThanOrderByExpirationDateAsc(
                        today, today.plusDays(settingsService.getSettings().getExpiringSoonDays()), 0)) {
            checkExpiration(batch);
        }
    }

    public List<Notification> getNotifications() {
        refreshSystemNotifications();
        return notificationRepository.findTop100ByOrderByCreatedAtDesc();
    }

    public long getUnreadCount() {
        return notificationRepository.countByReadFalse();
    }

    public void markRead(Long id) {
        notificationRepository.findById(id).ifPresent(n -> {
            n.setRead(true);
            notificationRepository.save(n);
        });
    }

    public void markAllRead() {
        List<Notification> unread = notificationRepository.findByReadFalse();
        for (Notification n : unread) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unread);
    }
}
