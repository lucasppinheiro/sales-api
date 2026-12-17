package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.SaleHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SaleHistoryRepository extends JpaRepository<SaleHistory, Long> {

    List<SaleHistory> findBySaleIdOrderById(Long saleId);
}
