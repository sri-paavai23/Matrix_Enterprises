package com.matrixai.repository;

import com.matrixai.entity.PurchaseItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, String> {
    List<PurchaseItem> findByPurchaseId(String purchaseId);
}

