package com.lucas.salesapi.service;

import com.lucas.salesapi.domain.Product;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.ProductRequest;
import com.lucas.salesapi.dto.ProductResponse;
import com.lucas.salesapi.exception.ResourceNotFoundException;
import com.lucas.salesapi.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Sort BY_NAME = Sort.by("name", "id");

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        Product product = new Product(request.name().trim(), request.price());
        return ProductResponse.fromEntity(productRepository.save(product));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> listProducts(int page, int size) {
        return PageResponse.from(productRepository
            .findAll(PageRequest.of(page, size, BY_NAME))
            .map(ProductResponse::fromEntity));
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return ProductResponse.fromEntity(findProduct(id));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = findProduct(id);
        product.update(request.name().trim(), request.price());
        return ProductResponse.fromEntity(product);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Produto nao encontrado: " + id));
    }
}
