package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Sale;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {

    @Query("select s.sellerId as sellerId, "
        + "latest.sellerName as sellerName, "
        + "coalesce(sum(s.value), 0) as totalSales "
        + "from Sale s "
        + "join Sale latest on latest.id = "
        + "(select max(other.id) from Sale other where other.sellerId = s.sellerId) "
        + "where s.saleDate between :startDate and :endDate "
        + "group by s.sellerId, latest.sellerName "
        + "order by sum(s.value) desc, s.sellerId")
    List<VendorSalesSummaryProjection> summarizeByPeriod(@Param("startDate") LocalDate startDate,
                                                         @Param("endDate") LocalDate endDate);

    interface VendorSalesSummaryProjection {
        Long getSellerId();

        String getSellerName();

        BigDecimal getTotalSales();
    }
}
