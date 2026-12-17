package com.lucas.salesapi.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Dados que uma venda tinha antes de ser alterada. */
@Entity
@Table(name = "sale_history")
public class SaleHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sale_id", nullable = false)
    private Long saleId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "action", nullable = false, length = 20)
    private SaleHistoryAction action;

    @Column(name = "reason")
    private String reason;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    @Column(name = "previous_sale_date", nullable = false)
    private LocalDate previousSaleDate;

    @Column(name = "previous_sale_value", nullable = false, precision = 15, scale = 2)
    private BigDecimal previousValue;

    @Column(name = "previous_seller_id", nullable = false)
    private Long previousSellerId;

    @Column(name = "previous_seller_name", nullable = false, length = 120)
    private String previousSellerName;

    @ElementCollection
    @CollectionTable(name = "sale_history_items", joinColumns = @JoinColumn(name = "sale_history_id"))
    @OrderBy("productId")
    private List<SaleHistoryItem> previousItems = new ArrayList<>();

    protected SaleHistory() {
    }

    /** Deve ser chamado antes de alterar a venda, pois copia os dados atuais dela. */
    public static SaleHistory beforeCorrection(Sale sale) {
        return new SaleHistory(sale, SaleHistoryAction.CORRECTION, null);
    }

    /** Deve ser chamado antes de alterar a venda, pois copia os dados atuais dela. */
    public static SaleHistory beforeCancellation(Sale sale, String reason) {
        return new SaleHistory(sale, SaleHistoryAction.CANCELLATION, reason);
    }

    private SaleHistory(Sale sale, SaleHistoryAction action, String reason) {
        this.saleId = sale.getId();
        this.action = action;
        this.reason = reason;
        this.changedAt = Instant.now();
        this.previousSaleDate = sale.getSaleDate();
        this.previousValue = sale.getValue();
        this.previousSellerId = sale.getSeller().getId();
        this.previousSellerName = sale.getSeller().getName();
        sale.getItems().forEach(item -> this.previousItems.add(new SaleHistoryItem(item)));
    }

    public SaleHistoryAction getAction() {
        return action;
    }

    public String getReason() {
        return reason;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public LocalDate getPreviousSaleDate() {
        return previousSaleDate;
    }

    public BigDecimal getPreviousValue() {
        return previousValue;
    }

    public Long getPreviousSellerId() {
        return previousSellerId;
    }

    public String getPreviousSellerName() {
        return previousSellerName;
    }

    public List<SaleHistoryItem> getPreviousItems() {
        return Collections.unmodifiableList(previousItems);
    }
}
