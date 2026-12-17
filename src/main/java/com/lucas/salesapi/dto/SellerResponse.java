package com.lucas.salesapi.dto;

import com.lucas.salesapi.domain.Seller;

public record SellerResponse(Long id, String name) {

    public static SellerResponse fromEntity(Seller seller) {
        return new SellerResponse(seller.getId(), seller.getName());
    }
}
