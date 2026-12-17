package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Sale;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {

    /** Bloqueia a venda até o fim da transação, para que alterações simultâneas ocorram uma por vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id = :id")
    Optional<Sale> findByIdForUpdate(@Param("id") Long id);

    @Query("select seller.id as sellerId, "
        + "seller.name as sellerName, "
        + "sum(s.value) as totalSales "
        + "from Sale s "
        + "join s.seller seller "
        + "where s.status = com.lucas.salesapi.domain.SaleStatus.ACTIVE "
        + "and s.saleDate between :startDate and :endDate "
        + "group by seller.id, seller.name "
        + "order by sum(s.value) desc, seller.id")
    List<VendorSalesSummaryProjection> summarizeByPeriod(@Param("startDate") LocalDate startDate,
                                                         @Param("endDate") LocalDate endDate);

    interface VendorSalesSummaryProjection {
        Long getSellerId();

        String getSellerName();

        BigDecimal getTotalSales();
    }
}
