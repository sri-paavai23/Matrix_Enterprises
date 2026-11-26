package com.matrixai.repository;

import com.matrixai.entity.ManufacturerMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ManufacturerMasterRepository extends JpaRepository<ManufacturerMaster, String> {
    Optional<ManufacturerMaster> findByNameIgnoreCase(String name);
    List<ManufacturerMaster> findAllByOrderByNameAsc();
    boolean existsByNameIgnoreCase(String name);
}
