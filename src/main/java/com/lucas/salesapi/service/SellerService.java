package com.lucas.salesapi.service;

import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SellerRequest;
import com.lucas.salesapi.dto.SellerResponse;
import com.lucas.salesapi.exception.ResourceNotFoundException;
import com.lucas.salesapi.repository.SellerRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SellerService {

    private static final Sort BY_NAME = Sort.by("name", "id");

    private final SellerRepository sellerRepository;

    public SellerService(SellerRepository sellerRepository) {
        this.sellerRepository = sellerRepository;
    }

    @Transactional
    public SellerResponse createSeller(SellerRequest request) {
        return SellerResponse.fromEntity(sellerRepository.save(new Seller(request.name().trim())));
    }

    @Transactional(readOnly = true)
    public PageResponse<SellerResponse> listSellers(int page, int size) {
        return PageResponse.from(sellerRepository
            .findAll(PageRequest.of(page, size, BY_NAME))
            .map(SellerResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public SellerResponse getSeller(Long id) {
        return SellerResponse.fromEntity(findSeller(id));
    }

    @Transactional
    public SellerResponse updateSeller(Long id, SellerRequest request) {
        Seller seller = findSeller(id);
        seller.rename(request.name().trim());
        return SellerResponse.fromEntity(seller);
    }

    private Seller findSeller(Long id) {
        return sellerRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Vendedor nao encontrado: " + id));
    }
}
