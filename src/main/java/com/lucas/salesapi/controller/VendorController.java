package com.lucas.salesapi.controller;

import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SellerRequest;
import com.lucas.salesapi.dto.SellerResponse;
import com.lucas.salesapi.dto.VendorSalesSummaryResponse;
import com.lucas.salesapi.exception.ApiErrorResponse;
import com.lucas.salesapi.service.SellerService;
import com.lucas.salesapi.service.VendorReportService;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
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
@RequestMapping("/api/v1/vendors")
@Tag(name = "Vendedores", description = "Cadastro de vendedores e resumo de vendas")
public class VendorController {

    private final SellerService sellerService;
    private final VendorReportService vendorReportService;

    public VendorController(SellerService sellerService, VendorReportService vendorReportService) {
        this.sellerService = sellerService;
        this.vendorReportService = vendorReportService;
    }

    @PostMapping
    @Operation(summary = "Cadastra um vendedor")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Vendedor cadastrado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<SellerResponse> createSeller(@Valid @RequestBody SellerRequest request) {
        SellerResponse response = sellerService.createSeller(request);
        return ResponseEntity.created(URI.create("/api/v1/vendors/" + response.id())).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista vendedores em ordem alfabética")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de vendedores"),
        @ApiResponse(responseCode = "400", description = "Paginação inválida",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public PageResponse<SellerResponse> listSellers(
        @RequestParam(defaultValue = "0")
        @Min(value = 0, message = "A pagina deve ser maior ou igual a zero.")
        int page,
        @RequestParam(defaultValue = "20")
        @Min(value = 1, message = "O tamanho da pagina deve estar entre 1 e 100.")
        @Max(value = 100, message = "O tamanho da pagina deve estar entre 1 e 100.")
        int size
    ) {
        return sellerService.listSellers(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um vendedor pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Vendedor encontrado"),
        @ApiResponse(responseCode = "404", description = "Vendedor não encontrado",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public SellerResponse getSeller(@Parameter(example = "1") @PathVariable Long id) {
        return sellerService.getSeller(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera o nome de um vendedor",
        description = "O novo nome aparece em todas as vendas dele; o histórico mantém o nome da época.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Vendedor alterado"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Vendedor não encontrado",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public SellerResponse updateSeller(@Parameter(example = "1") @PathVariable Long id,
                                       @Valid @RequestBody SellerRequest request) {
        return sellerService.updateSeller(id, request);
    }

    @GetMapping("/summary")
    @Operation(summary = "Resume as vendas por vendedor em um período")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Resumo gerado com sucesso"),
        @ApiResponse(responseCode = "400", description = "Período inválido",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public List<VendorSalesSummaryResponse> getSummaryByPeriod(
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-10-01")
        LocalDate startDate,
        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-12-15")
        LocalDate endDate
    ) {
        return vendorReportService.getSummaryByPeriod(startDate, endDate);
    }
}
