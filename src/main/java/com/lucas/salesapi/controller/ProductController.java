package com.lucas.salesapi.controller;

import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.ProductRequest;
import com.lucas.salesapi.dto.ProductResponse;
import com.lucas.salesapi.dto.TopSellingProductResponse;
import com.lucas.salesapi.exception.ApiErrorResponse;
import com.lucas.salesapi.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Produtos", description = "Cadastro de produtos e relatório dos mais vendidos")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @Operation(summary = "Cadastra um produto")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Produto cadastrado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) {
        ProductResponse response = productService.createProduct(request);
        return ResponseEntity.created(URI.create("/api/v1/products/" + response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista produtos em ordem alfabética")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de produtos"),
        @ApiResponse(responseCode = "400", description = "Paginação inválida",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public PageResponse<ProductResponse> listProducts(
        @RequestParam(defaultValue = "0")
        @Min(value = 0, message = "A pagina deve ser maior ou igual a zero.")
        int page,
        @RequestParam(defaultValue = "20")
        @Min(value = 1, message = "O tamanho da pagina deve estar entre 1 e 100.")
        @Max(value = 100, message = "O tamanho da pagina deve estar entre 1 e 100.")
        int size
    ) {
        return productService.listProducts(page, size);
    }

    @GetMapping("/top-selling")
    @Operation(summary = "Mostra os produtos mais vendidos em um período",
        description = "Ordena pela quantidade vendida e, em caso de empate, pelo valor. Ignora vendas canceladas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Relatório gerado com sucesso"),
        @ApiResponse(responseCode = "400", description = "Período ou limite inválido",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public List<TopSellingProductResponse> getTopSelling(
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-10-01")
        LocalDate startDate,
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-12-15")
        LocalDate endDate,
        @RequestParam(defaultValue = "10")
        @Min(value = 1, message = "O limite deve estar entre 1 e 50.")
        @Max(value = 50, message = "O limite deve estar entre 1 e 50.")
        int limit
    ) {
        return productService.getTopSelling(startDate, endDate, limit);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um produto pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto encontrado"),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ProductResponse getProduct(@Parameter(example = "1") @PathVariable Long id) {
        return productService.getProduct(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera o nome e o preço de um produto",
        description = "O novo preço vale para as próximas vendas; as já registradas mantêm o preço da época.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Produto alterado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Produto não encontrado",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ProductResponse updateProduct(@Parameter(example = "1") @PathVariable Long id,
                                         @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(id, request);
    }
}
