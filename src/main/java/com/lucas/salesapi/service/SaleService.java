package com.lucas.salesapi.service;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.dto.CreateSaleRequest;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SaleFilter;
import com.lucas.salesapi.dto.SaleResponse;
import com.lucas.salesapi.exception.ResourceNotFoundException;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SaleSpecifications;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    // O id desempata vendas da mesma data; sem ele, uma venda poderia se repetir entre páginas.
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "saleDate", "id");

    private final SaleRepository saleRepository;

    public SaleService(SaleRepository saleRepository) {
        this.saleRepository = saleRepository;
    }

    @Transactional
    public SaleResponse createSale(CreateSaleRequest request) {
        Sale sale = new Sale(
            request.getSaleDate(),
            request.getValue(),
            request.getSellerId(),
            request.getSellerName().trim()
        );

        Sale savedSale = saleRepository.save(sale);
        return SaleResponse.fromEntity(savedSale);
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleResponse> listSales(SaleFilter filter, int page, int size) {
        PeriodValidator.validate(filter.startDate(), filter.endDate());

        return PageResponse.from(saleRepository
            .findAll(SaleSpecifications.matching(filter), PageRequest.of(page, size, NEWEST_FIRST))
            .map(SaleResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public SaleResponse getSale(Long id) {
        return saleRepository.findById(id)
            .map(SaleResponse::fromEntity)
            .orElseThrow(() -> new ResourceNotFoundException("Venda nao encontrada: " + id));
    }
}
