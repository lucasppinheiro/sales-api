package com.lucas.salesapi.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "sales")
public class Sale {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "sale_value", nullable = false, precision = 15, scale = 2)
    private BigDecimal value;

    @Column(name = "seller_id", nullable = false)
    private Long sellerId;

    @Column(name = "seller_name", nullable = false, length = 120)
    private String sellerName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private SaleStatus status = SaleStatus.ACTIVE;

    protected Sale() {
    }

    public Sale(LocalDate saleDate, BigDecimal value, Long sellerId, String sellerName) {
        this.saleDate = saleDate;
        this.value = value;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
    }

    public void correct(LocalDate saleDate, BigDecimal value, Long sellerId, String sellerName) {
        this.saleDate = saleDate;
        this.value = value;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
    }

    public void cancel() {
        this.status = SaleStatus.CANCELLED;
    }

    public boolean isCancelled() {
        return status == SaleStatus.CANCELLED;
    }

    public boolean hasSameData(LocalDate saleDate, BigDecimal value, Long sellerId, String sellerName) {
        // compareTo ignora a escala: 10.0 e 10.00 são o mesmo valor.
        return this.saleDate.equals(saleDate)
            && this.value.compareTo(value) == 0
            && this.sellerId.equals(sellerId)
            && this.sellerName.equals(sellerName);
    }

    public Long getId() {
        return id;
    }

    public LocalDate getSaleDate() {
        return saleDate;
    }

    public BigDecimal getValue() {
        return value;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public SaleStatus getStatus() {
        return status;
    }
}
