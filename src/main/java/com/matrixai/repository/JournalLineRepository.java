package com.matrixai.repository;

import com.matrixai.entity.JournalLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JournalLineRepository extends JpaRepository<JournalLine, String> {
    List<JournalLine> findByJournalEntryId(String journalEntryId);
    List<JournalLine> findByLedgerId(String ledgerId);
}

