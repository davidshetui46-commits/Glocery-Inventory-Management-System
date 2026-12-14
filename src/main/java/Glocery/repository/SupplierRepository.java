package Glocery.repository;

import Glocery.model.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    List<Supplier> findByNameContainingIgnoreCaseOrderByCreatedAtDesc(String name);
    List<Supplier> findAllByOrderByCreatedAtDesc();
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
    long countByStatusIgnoreCase(String status);
}
