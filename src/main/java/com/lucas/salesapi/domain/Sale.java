package com.lucas.salesapi.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "status", nullable = false, length = 20)
    private SaleStatus status = SaleStatus.ACTIVE;

    /** Vazia nas vendas registradas antes de existir o cadastro de produtos. */
    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<SaleItem> items = new ArrayList<>();

    protected Sale() {
    }

    public Sale(LocalDate saleDate, Seller seller, Map<Product, Integer> quantities) {
        update(saleDate, seller, quantities);
    }

    public void correct(LocalDate saleDate, Seller seller, Map<Product, Integer> quantities) {
        update(saleDate, seller, quantities);
    }

    private void update(LocalDate saleDate, Seller seller, Map<Product, Integer> quantities) {
        this.saleDate = saleDate;
        this.seller = seller;
        updateItems(quantities);
        this.value = items.stream().map(SaleItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Produto que já estava na venda mantém o preço registrado; só os novos usam o preço atual. */
    private void updateItems(Map<Product, Integer> quantities) {
        Map<Long, SaleItem> currentItems = items.stream()
            .collect(Collectors.toMap(item -> item.getProduct().getId(), Function.identity()));

        quantities.forEach((product, quantity) -> {
            SaleItem currentItem = currentItems.remove(product.getId());
            if (currentItem == null) {
                items.add(new SaleItem(this, product, quantity));
            } else {
                currentItem.changeQuantity(quantity);
            }
        });
        items.removeAll(currentItems.values());
    }

    public void cancel() {
        this.status = SaleStatus.CANCELLED;
    }

    public boolean isCancelled() {
        return status == SaleStatus.CANCELLED;
    }

    public boolean hasSameData(LocalDate saleDate, Seller seller, Map<Product, Integer> quantities) {
        Map<Long, Integer> currentQuantities = items.stream()
            .collect(Collectors.toMap(item -> item.getProduct().getId(), SaleItem::getQuantity));
        Map<Long, Integer> newQuantities = quantities.entrySet().stream()
            .collect(Collectors.toMap(entry -> entry.getKey().getId(), Map.Entry::getValue));

        return this.saleDate.equals(saleDate)
            && this.seller.getId().equals(seller.getId())
            && currentQuantities.equals(newQuantities);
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

    public Seller getSeller() {
        return seller;
    }

    public List<SaleItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public SaleStatus getStatus() {
        return status;
    }
}
