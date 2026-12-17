package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Product;
import com.lucas.salesapi.dto.TopSellingProductResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("select new com.lucas.salesapi.dto.TopSellingProductResponse("
        + "product.id, product.name, sum(item.quantity), sum(item.unitPrice * item.quantity)) "
        + "from SaleItem item "
        + "join item.product product "
        + "join item.sale sale "
        + "where sale.status = com.lucas.salesapi.domain.SaleStatus.ACTIVE "
        + "and sale.saleDate between :startDate and :endDate "
        + "group by product.id, product.name "
        + "order by sum(item.quantity) desc, sum(item.unitPrice * item.quantity) desc, product.id")
    List<TopSellingProductResponse> findTopSelling(@Param("startDate") LocalDate startDate,
                                                   @Param("endDate") LocalDate endDate,
                                                   Limit limit);
}
