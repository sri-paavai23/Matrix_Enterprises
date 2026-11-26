package com.matrixai.repository;

import com.matrixai.entity.ProductTypeMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductTypeMasterRepository extends JpaRepository<ProductTypeMaster, String> {
    Optional<ProductTypeMaster> findByNameIgnoreCase(String name);
    List<ProductTypeMaster> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}
