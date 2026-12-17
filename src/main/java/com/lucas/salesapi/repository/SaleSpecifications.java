package com.lucas.salesapi.repository;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.dto.SaleFilter;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class SaleSpecifications {

    private SaleSpecifications() {
    }

    public static Specification<Sale> matching(SaleFilter filter) {
        return (sale, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (filter.startDate() != null) {
                conditions.add(builder.greaterThanOrEqualTo(sale.get("saleDate"), filter.startDate()));
            }
            if (filter.endDate() != null) {
                conditions.add(builder.lessThanOrEqualTo(sale.get("saleDate"), filter.endDate()));
            }
            if (filter.sellerId() != null) {
                conditions.add(builder.equal(sale.get("seller").get("id"), filter.sellerId()));
            }
            if (filter.status() != null) {
                conditions.add(builder.equal(sale.get("status"), filter.status()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        };
    }
}
