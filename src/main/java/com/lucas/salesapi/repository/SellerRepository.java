package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Seller;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<Seller, Long> {
}
