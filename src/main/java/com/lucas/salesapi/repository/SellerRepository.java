package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Seller;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<Seller, Long> {

    Optional<Seller> findFirstByNameOrderById(String name);
}
