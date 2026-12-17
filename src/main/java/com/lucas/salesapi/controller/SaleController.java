package com.lucas.salesapi.controller;

import com.lucas.salesapi.domain.SaleStatus;
import com.lucas.salesapi.dto.CancelSaleRequest;
import com.lucas.salesapi.dto.PageResponse;
import com.lucas.salesapi.dto.SaleFilter;
import com.lucas.salesapi.dto.SaleHistoryResponse;
import com.lucas.salesapi.dto.SaleRequest;
import com.lucas.salesapi.dto.SaleResponse;
import com.lucas.salesapi.exception.ApiErrorResponse;
import com.lucas.salesapi.service.SaleService;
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
@RequestMapping("/api/v1/sales")
@Tag(name = "Vendas", description = "Registro, consulta, correção e cancelamento de vendas")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    @PostMapping
    @Operation(summary = "Registra uma venda",
        description = "O total é calculado com o preço atual de cada produto, que fica guardado na venda.")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Venda registrada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<SaleResponse> createSale(@Valid @RequestBody SaleRequest request) {
        SaleResponse response = saleService.createSale(request);
        URI location = URI.create("/api/v1/sales/" + response.getId());
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lista vendas, da mais recente para a mais antiga",
        description = "Todos os filtros são opcionais e podem ser combinados.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Página de vendas"),
        @ApiResponse(responseCode = "400", description = "Filtro ou paginação inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public PageResponse<SaleResponse> listSales(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-10-01")
        LocalDate startDate,
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(example = "2026-12-15")
        LocalDate endDate,
        @RequestParam(required = false)
        @Parameter(example = "1")
        Long sellerId,
        @RequestParam(required = false)
        @Parameter(description = "Sem este filtro, a lista inclui também as canceladas")
        SaleStatus status,
        @RequestParam(defaultValue = "0")
        @Min(value = 0, message = "A pagina deve ser maior ou igual a zero.")
        int page,
        @RequestParam(defaultValue = "20")
        @Min(value = 1, message = "O tamanho da pagina deve estar entre 1 e 100.")
        @Max(value = 100, message = "O tamanho da pagina deve estar entre 1 e 100.")
        int size
    ) {
        return saleService.listSales(new SaleFilter(startDate, endDate, sellerId, status), page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma venda pelo identificador")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda encontrada"),
        @ApiResponse(responseCode = "404", description = "Venda não encontrada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public SaleResponse getSale(@Parameter(example = "1") @PathVariable Long id) {
        return saleService.getSale(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Corrige uma venda",
        description = "Substitui os dados da venda e guarda os anteriores no histórico. "
            + "Produtos que já estavam na venda mantêm o preço registrado.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda corrigida"),
        @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Venda não encontrada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "409", description = "Venda já cancelada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public SaleResponse correctSale(@Parameter(example = "1") @PathVariable Long id,
                                    @Valid @RequestBody SaleRequest request) {
        return saleService.correctSale(id, request);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancela uma venda",
        description = "A venda continua disponível para consulta, mas sai do resumo por vendedor.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Venda cancelada"),
        @ApiResponse(responseCode = "400", description = "Motivo não informado",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "404", description = "Venda não encontrada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))),
        @ApiResponse(responseCode = "409", description = "Venda já cancelada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public SaleResponse cancelSale(@Parameter(example = "1") @PathVariable Long id,
                                   @Valid @RequestBody CancelSaleRequest request) {
        return saleService.cancelSale(id, request);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Mostra as alterações de uma venda",
        description = "Cada item traz os dados que a venda tinha antes da alteração, do mais antigo ao mais novo.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Histórico da venda; vazio se ela nunca foi alterada"),
        @ApiResponse(responseCode = "404", description = "Venda não encontrada",
            content = @Content(schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public List<SaleHistoryResponse> getHistory(@Parameter(example = "1") @PathVariable Long id) {
        return saleService.getHistory(id);
    }
}
