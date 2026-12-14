package Glocery.services;

import Glocery.model.Category;
import Glocery.model.Product;
import Glocery.repository.CategoryRepository;
import Glocery.repository.ProductRepository;
import Glocery.repository.SaleRepository;
import Glocery.repository.StockBatchRepository;
import Glocery.repository.StockMovementRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final StockBatchRepository stockBatchRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SaleRepository saleRepository;

    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository,
                          StockBatchRepository stockBatchRepository,
                          StockMovementRepository stockMovementRepository,
                          SaleRepository saleRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.stockBatchRepository = stockBatchRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.saleRepository = saleRepository;
    }

    public List<Product> getProducts(String q) {
        if (q == null || q.trim().isEmpty()) {
            return productRepository.findAllByOrderByCreatedAtDesc();
        }
        String t = q.trim();
        return productRepository
                .findByNameContainingIgnoreCaseOrSkuContainingIgnoreCaseOrBarcodeContainingIgnoreCaseOrderByCreatedAtDesc(t, t, t);
    }

    public List<Category> getCategoriesForSelect() {
        return categoryRepository.findAllByOrderByCreatedAtDesc();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new RuntimeException("Product not found"));
    }

    public void createProduct(String name, String sku, String barcode, Long categoryId, String price, String status) {
        Product p = new Product();
        apply(p, name, sku, barcode, categoryId, price, status, true);
        p.setStockQuantity(0);
        p.setCreatedAt(LocalDateTime.now());
        p.setUpdatedAt(LocalDateTime.now());
        productRepository.save(p);
    }

    public void updateProduct(Long id, String name, String sku, String barcode, Long categoryId, String price, String status) {
        Product p = getProductById(id);
        apply(p, name, sku, barcode, categoryId, price, status, false);
        p.setUpdatedAt(LocalDateTime.now());
        productRepository.save(p);
    }

    public void deleteProduct(Long id) {
        Product product = getProductById(id);
        if (saleRepository.existsByProductId(id)
                || stockBatchRepository.existsByProductId(id)
                || stockMovementRepository.existsByProductId(id)) {
            throw new IllegalArgumentException(
                    "Cannot delete product: it has stock or sales history. Set it to INACTIVE instead.");
        }
        productRepository.delete(product);
    }

    public long getTotalProducts() { return productRepository.count(); }
    public long getActiveProducts() { return productRepository.countByStatusIgnoreCase("ACTIVE"); }

    private void apply(Product p, String name, String sku, String barcode, Long categoryId, String price, String status, boolean isNew) {
        String cleanedName = clean(name);
        String cleanedSku = clean(sku).toUpperCase();
        if (cleanedName.isEmpty()) throw new IllegalArgumentException("Product name is required");
        if (cleanedSku.isEmpty()) throw new IllegalArgumentException("Product SKU is required");
        if (categoryId == null) throw new IllegalArgumentException("Category is required");

        boolean skuExists = isNew
                ? productRepository.existsBySkuIgnoreCase(cleanedSku)
                : productRepository.existsBySkuIgnoreCaseAndIdNot(cleanedSku, p.getId());
        if (skuExists) throw new IllegalArgumentException("Product SKU already exists");

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));

        BigDecimal parsedPrice;
        try {
            parsedPrice = new BigDecimal(clean(price));
        } catch (Exception e) {
            throw new IllegalArgumentException("Valid price is required");
        }
        if (parsedPrice.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Price cannot be negative");

        p.setName(cleanedName);
        p.setSku(cleanedSku);
        p.setBarcode(clean(barcode));
        p.setCategory(category);
        p.setPrice(parsedPrice);
        p.setStatus("INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE");
    }

    private String clean(String v) { return v == null ? "" : v.trim(); }
}
