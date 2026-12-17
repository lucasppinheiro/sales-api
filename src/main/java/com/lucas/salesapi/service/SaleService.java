package com.lucas.salesapi.service;

import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.SaleHistory;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SaleFilter;
import com.lucas.salesapi.dto.SaleHistoryResponse;
import com.lucas.salesapi.dto.SaleRequest;
import com.lucas.salesapi.dto.SaleResponse;
import com.lucas.salesapi.exception.ConflictException;
import com.lucas.salesapi.exception.ResourceNotFoundException;
import com.lucas.salesapi.repository.SaleHistoryRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SaleSpecifications;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    // O id desempata vendas da mesma data; sem ele, uma venda poderia se repetir entre páginas.
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "saleDate", "id");

    private final SaleRepository saleRepository;
    private final SaleHistoryRepository saleHistoryRepository;

    public SaleService(SaleRepository saleRepository, SaleHistoryRepository saleHistoryRepository) {
        this.saleRepository = saleRepository;
        this.saleHistoryRepository = saleHistoryRepository;
    }

    @Transactional
    public SaleResponse createSale(SaleRequest request) {
        Sale sale = new Sale(
            request.getSaleDate(),
            request.getValue(),
            request.getSellerId(),
            request.getSellerName().trim()
        );

        Sale savedSale = saleRepository.save(sale);
        return SaleResponse.fromEntity(savedSale);
    }

    @Transactional
    public SaleResponse correctSale(Long id, SaleRequest request) {
        Sale sale = findSaleToChange(id);
        String sellerName = request.getSellerName().trim();

        // Repetir a mesma correção não muda nada nem cria outro registro no histórico.
        if (!sale.hasSameData(request.getSaleDate(), request.getValue(), request.getSellerId(), sellerName)) {
            saleHistoryRepository.save(SaleHistory.beforeCorrection(sale));
            sale.correct(request.getSaleDate(), request.getValue(), request.getSellerId(), sellerName);
        }
        return SaleResponse.fromEntity(sale);
    }

    @Transactional
    public SaleResponse cancelSale(Long id, CancelSaleRequest request) {
        Sale sale = findSaleToChange(id);
        saleHistoryRepository.save(SaleHistory.beforeCancellation(sale, request.reason().trim()));
        sale.cancel();
        return SaleResponse.fromEntity(sale);
    }

    @Transactional(readOnly = true)
    public List<SaleHistoryResponse> getHistory(Long id) {
        findSale(id);
        return saleHistoryRepository.findBySaleIdOrderById(id)
            .stream()
            .map(SaleHistoryResponse::fromEntity)
            .toList();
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
        return SaleResponse.fromEntity(findSale(id));
    }

    private Sale findSaleToChange(Long id) {
        Sale sale = saleRepository.findByIdForUpdate(id).orElseThrow(() -> saleNotFound(id));
        if (sale.isCancelled()) {
            throw new ConflictException("A venda " + id + " esta cancelada e nao pode ser alterada.");
        }
        return sale;
    }

    private Sale findSale(Long id) {
        return saleRepository.findById(id).orElseThrow(() -> saleNotFound(id));
    }

    private ResourceNotFoundException saleNotFound(Long id) {
        return new ResourceNotFoundException("Venda nao encontrada: " + id);
    }
}
