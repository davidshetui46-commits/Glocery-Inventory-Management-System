package Glocery.services;

import Glocery.model.Supplier;
import Glocery.repository.StockBatchRepository;
import Glocery.repository.SupplierRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final StockBatchRepository stockBatchRepository;

    public SupplierService(SupplierRepository supplierRepository, StockBatchRepository stockBatchRepository) {
        this.supplierRepository = supplierRepository;
        this.stockBatchRepository = stockBatchRepository;
    }

    public List<Supplier> getSuppliers(String q) {
        if (q == null || q.trim().isEmpty()) {
            return supplierRepository.findAllByOrderByCreatedAtDesc();
        }
        return supplierRepository.findByNameContainingIgnoreCaseOrderByCreatedAtDesc(q.trim());
    }

    public Supplier getSupplierById(Long id) {
        return supplierRepository.findById(id).orElseThrow(() -> new RuntimeException("Supplier not found"));
    }

    public void createSupplier(String name, String contactPerson, String phone, String email, String address, String status) {
        String cleanedName = clean(name);
        if (cleanedName.isEmpty()) throw new IllegalArgumentException("Supplier name is required");
        if (supplierRepository.existsByNameIgnoreCase(cleanedName)) throw new IllegalArgumentException("Supplier name already exists");

        Supplier s = new Supplier();
        s.setName(cleanedName);
        s.setContactPerson(clean(contactPerson));
        s.setPhone(clean(phone));
        s.setEmail(clean(email));
        s.setAddress(clean(address));
        s.setStatus(normalizeStatus(status));
        s.setCreatedAt(LocalDateTime.now());
        s.setUpdatedAt(LocalDateTime.now());
        supplierRepository.save(s);
    }

    public void updateSupplier(Long id, String name, String contactPerson, String phone, String email, String address, String status) {
        Supplier s = getSupplierById(id);
        String cleanedName = clean(name);
        if (cleanedName.isEmpty()) throw new IllegalArgumentException("Supplier name is required");
        if (supplierRepository.existsByNameIgnoreCaseAndIdNot(cleanedName, id)) throw new IllegalArgumentException("Supplier name already exists");

        s.setName(cleanedName);
        s.setContactPerson(clean(contactPerson));
        s.setPhone(clean(phone));
        s.setEmail(clean(email));
        s.setAddress(clean(address));
        s.setStatus(normalizeStatus(status));
        s.setUpdatedAt(LocalDateTime.now());
        supplierRepository.save(s);
    }

    public void deleteSupplier(Long id) {
        Supplier supplier = getSupplierById(id);
        if (stockBatchRepository.existsBySupplierId(id)) {
            throw new IllegalArgumentException(
                    "Cannot delete supplier: it has stock batches. Set it to INACTIVE instead.");
        }
        supplierRepository.delete(supplier);
    }

    public long getTotalSuppliers() { return supplierRepository.count(); }
    public long getActiveSuppliers() { return supplierRepository.countByStatusIgnoreCase("ACTIVE"); }

    private String clean(String v) { return v == null ? "" : v.trim(); }
    private String normalizeStatus(String status) { return "INACTIVE".equalsIgnoreCase(status) ? "INACTIVE" : "ACTIVE"; }
}
