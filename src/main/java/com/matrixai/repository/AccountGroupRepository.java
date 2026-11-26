package com.matrixai.repository;

import com.matrixai.entity.AccountGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AccountGroupRepository extends JpaRepository<AccountGroup, String> {
    Optional<AccountGroup> findByName(String name);
}

