package com.lucas.salesapi.service;

import com.lucas.salesapi.domain.Product;
import com.lucas.salesapi.domain.Sale;
import com.lucas.salesapi.domain.SaleHistory;
import com.lucas.salesapi.domain.Seller;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SaleFilter;
import com.lucas.salesapi.dto.SaleHistoryResponse;
import com.lucas.salesapi.dto.SaleItemRequest;
import com.lucas.salesapi.dto.SaleRequest;
import com.lucas.salesapi.dto.SaleResponse;
import com.lucas.salesapi.exception.BusinessException;
import com.lucas.salesapi.exception.ConflictException;
import com.lucas.salesapi.exception.ResourceNotFoundException;
import com.lucas.salesapi.repository.ProductRepository;
import com.lucas.salesapi.repository.SaleHistoryRepository;
import com.lucas.salesapi.repository.SaleRepository;
import com.lucas.salesapi.repository.SaleSpecifications;
import com.lucas.salesapi.repository.SellerRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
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
    private final SellerRepository sellerRepository;
    private final ProductRepository productRepository;

    public SaleService(SaleRepository saleRepository, SaleHistoryRepository saleHistoryRepository,
                       SellerRepository sellerRepository, ProductRepository productRepository) {
        this.saleRepository = saleRepository;
        this.saleHistoryRepository = saleHistoryRepository;
        this.sellerRepository = sellerRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public SaleResponse createSale(SaleRequest request) {
        Sale sale = new Sale(
            request.getSaleDate(),
            findSeller(request.getSellerId()),
            findProducts(request.getItems())
        );

        Sale savedSale = saleRepository.save(sale);
        return SaleResponse.fromEntity(savedSale);
    }

    @Transactional
    public SaleResponse correctSale(Long id, SaleRequest request) {
        Sale sale = findSaleToChange(id);
        Seller seller = findSeller(request.getSellerId());
        Map<Product, Integer> quantities = findProducts(request.getItems());

        // Repetir a mesma correção não muda nada nem cria outro registro no histórico.
        if (!sale.hasSameData(request.getSaleDate(), seller, quantities)) {
            saleHistoryRepository.save(SaleHistory.beforeCorrection(sale));
            sale.correct(request.getSaleDate(), seller, quantities);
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

    // Vendedor e produtos vêm no corpo da requisição; se não existem, o pedido é inválido, e não a rota.
    private Seller findSeller(Long id) {
        return sellerRepository.findById(id)
            .orElseThrow(() -> new BusinessException("Vendedor nao encontrado: " + id));
    }

    private Map<Product, Integer> findProducts(List<SaleItemRequest> items) {
        Map<Long, Integer> quantitiesById = new LinkedHashMap<>();
        for (SaleItemRequest item : items) {
            if (quantitiesById.putIfAbsent(item.productId(), item.quantity()) != null) {
                throw new BusinessException("Produto repetido na venda: " + item.productId());
            }
        }

        Map<Long, Product> productsById = productRepository.findAllById(quantitiesById.keySet())
            .stream()
            .collect(Collectors.toMap(Product::getId, Function.identity()));

        Map<Product, Integer> quantities = new LinkedHashMap<>();
        quantitiesById.forEach((productId, quantity) -> {
            Product product = productsById.get(productId);
            if (product == null) {
                throw new BusinessException("Produto nao encontrado: " + productId);
            }
            quantities.put(product, quantity);
        });
        return quantities;
    }

    private Sale findSale(Long id) {
        return saleRepository.findById(id).orElseThrow(() -> saleNotFound(id));
    }

    private ResourceNotFoundException saleNotFound(Long id) {
        return new ResourceNotFoundException("Venda nao encontrada: " + id);
    }
}
