# Sales API

[![CI](https://github.com/lucasppinheiro/sales-api/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/lucasppinheiro/sales-api/actions/workflows/ci.yml)

Quanto cada vendedor vendeu em um período, e quais produtos saíram mais? A Sales API registra, corrige e cancela vendas sem perder o histórico, e responde a cada pergunta com uma única consulta.

**[Abrir a demo no Swagger](https://sales-api-production-70b4e5a1.up.railway.app/swagger-ui/index.html)** · [Ver um resumo pronto](https://sales-api-production-70b4e5a1.up.railway.app/api/v1/vendors/summary?startDate=2026-10-01&endDate=2026-12-15) · [Ver os mais vendidos](https://sales-api-production-70b4e5a1.up.railway.app/api/v1/products/top-selling?startDate=2026-10-01&endDate=2026-12-15)

> A demo usa hospedagem gratuita, que desliga após um tempo sem acesso. A primeira abertura pode levar alguns segundos; depois disso, responde normalmente. Se ela não abrir, use o [endereço reserva](https://sales-api-p2u8.onrender.com/swagger-ui/index.html), que demora cerca de um minuto. Todos os dados são fictícios.

![Documentação da API no Swagger UI, com os endpoints de vendas, vendedores e produtos](docs/swagger-ui.png)

## O que a API faz

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/v1/sales` | Registra uma venda |
| `GET` | `/api/v1/sales` | Lista vendas com filtros e paginação |
| `GET` | `/api/v1/sales/{id}` | Consulta uma venda |
| `PUT` | `/api/v1/sales/{id}` | Corrige uma venda |
| `POST` | `/api/v1/sales/{id}/cancel` | Cancela uma venda, com motivo |
| `GET` | `/api/v1/sales/{id}/history` | Mostra o que mudou em uma venda |
| `POST` `GET` | `/api/v1/vendors` | Cadastra e lista vendedores |
| `GET` `PUT` | `/api/v1/vendors/{id}` | Consulta e altera um vendedor |
| `GET` | `/api/v1/vendors/summary?startDate=AAAA-MM-DD&endDate=AAAA-MM-DD` | Resume as vendas por vendedor |
| `POST` `GET` | `/api/v1/products` | Cadastra e lista produtos |
| `GET` `PUT` | `/api/v1/products/{id}` | Consulta e altera um produto |
| `GET` | `/api/v1/products/top-selling?startDate=AAAA-MM-DD&endDate=AAAA-MM-DD` | Mostra os produtos mais vendidos |
| `GET` | `/actuator/health` | Verifica a saúde da aplicação |

Para registrar uma venda, basta informar o vendedor, os produtos e as quantidades. A API busca os preços e calcula o total:

```json
{
  "saleDate": "2026-12-10",
  "sellerId": 1,
  "items": [
    { "productId": 1, "quantity": 2 },
    { "productId": 2, "quantity": 1 }
  ]
}
```

A listagem de vendas aceita `startDate`, `endDate`, `sellerId`, `status` (`ACTIVE` ou `CANCELLED`), `page` e `size`, todos opcionais. Por exemplo, as vendas de novembro do vendedor 1:

```text
GET /api/v1/sales?startDate=2026-11-01&endDate=2026-11-30&sellerId=1
```

Exemplo de item do resumo:

```json
{
  "sellerId": 3,
  "sellerName": "Carla Souza Lima",
  "totalSales": 23504.00,
  "dailyAverageSales": 309.26
}
```

### Regras de negócio

- A data da venda é obrigatória e não pode estar no futuro.
- A venda tem de 1 a 100 itens, sem repetir produto, com quantidade inteira de 1 a 9.999.
- Vendedor e produtos precisam estar cadastrados.
- O total é calculado pela API; um valor enviado na requisição é ignorado.
- Cada item guarda o preço do momento da venda. Mudar o preço no cadastro não altera vendas já registradas.
- Em uma correção, o produto que já estava na venda mantém o preço registrado, e o produto novo entra com o preço atual.
- Corrigir ou cancelar uma venda guarda os dados anteriores no histórico.
- O cancelamento exige um motivo. A venda cancelada continua disponível para consulta, mas não pode mais ser alterada.
- O resumo e os mais vendidos ignoram vendas canceladas.
- A listagem traz as vendas mais recentes primeiro, com 20 por página e no máximo 100.
- Os mais vendidos são ordenados pela quantidade e, em caso de empate, pelo valor. O relatório traz 10 produtos por padrão e no máximo 50.
- A média diária considera todos os dias do período, inclusive os sem venda.
- A data final de um relatório não pode ser anterior à inicial.
- Vendas registradas antes do cadastro de produtos continuam válidas, mas sem itens. Elas entram no resumo por vendedor e não aparecem nos mais vendidos.

## Como funciona

```mermaid
flowchart LR
    cliente([Cliente HTTP]) --> controller
    subgraph api [Sales API]
        controller[Controllers<br/>validação e HTTP] --> service[Services<br/>regras de negócio]
        service --> repository[Repository<br/>Spring Data JPA]
        erros[Tratamento de erros<br/>resposta padronizada] -.-> controller
        flyway[Flyway<br/>migrações]
    end
    repository --> banco[(PostgreSQL)]
    flyway --> banco
```

**Tecnologias:** Java 21, Spring Boot 4.2, Spring Data JPA, PostgreSQL 16, Flyway, Docker, OpenAPI, JUnit, Mockito, Testcontainers, JaCoCo e GitHub Actions.

### Tabelas

```mermaid
erDiagram
    sellers ||--o{ sales : "faz"
    sales ||--o{ sale_items : "tem"
    products ||--o{ sale_items : "aparece em"
    sales ||--o{ sale_history : "guarda alterações"
    sale_history ||--o{ sale_history_items : "guarda itens"
    products {
        varchar name
        numeric price "preço atual"
    }
    sale_items {
        integer quantity
        numeric unit_price "preço no momento da venda"
    }
```

### Decisões técnicas

| Decisão | Motivo |
| --- | --- |
| `BigDecimal` e `NUMERIC(15,2)` para valores | Evita os erros de arredondamento de `double` em dinheiro |
| Soma e agrupamento feitos no banco | A API não precisa carregar todas as vendas do período na memória |
| Preço copiado para o item da venda | Um reajuste não muda o valor de vendas antigas |
| Total gravado na venda, além dos itens | Preserva o valor das vendas antigas, que não têm itens, e simplifica o resumo |
| Vendedores e produtos não podem ser excluídos | As vendas registradas dependem deles; chaves estrangeiras impedem a exclusão também no banco |
| Itens, vendedores e produtos buscados em lote na listagem | Evita repetir consultas para cada venda da página; um teste confere a quantidade |
| Cancelar muda a situação da venda, em vez de apagar a linha | O registro continua disponível para conferência |
| Histórico em tabela própria, gravado na mesma transação da alteração | A venda nunca muda sem que os dados anteriores fiquem guardados |
| Bloqueio da linha ao corrigir ou cancelar | Duas alterações simultâneas na mesma venda acontecem uma por vez |
| Flyway cria as tabelas e o Hibernate apenas valida | Toda mudança no banco fica versionada e pode ser revisada |
| Testes em H2 e também em PostgreSQL | O H2 dá retorno rápido; o PostgreSQL confirma o comportamento no banco real |
| Cache de classes (CDS) na imagem Docker | Com a compilação rápida da JVM, reduziu o início de cerca de 17 s para 5 s em um teste local com um núcleo de CPU |

## Executar com Docker

Requer somente o Docker. O comando inicia a API e um PostgreSQL já preenchido com vendas fictícias:

```bash
docker compose up --build
```

Depois, abra <http://localhost:8080/swagger-ui/index.html>. Para experimentar pelo terminal:

```bash
curl "http://localhost:8080/api/v1/vendors/summary?startDate=2026-10-01&endDate=2026-12-15"
```

```bash
curl -X POST http://localhost:8080/api/v1/sales \
  -H "Content-Type: application/json" \
  -d '{"saleDate":"2026-12-10","sellerId":1,"items":[{"productId":1,"quantity":2}]}'
```

Para encerrar, execute `docker compose down`. Acrescente `-v` somente se quiser apagar também os dados locais.

<details>
<summary>Executar com Maven</summary>

Requer Java 21 e um PostgreSQL acessível:

```bash
./mvnw spring-boot:run
```

No Windows, use `.\mvnw.cmd spring-boot:run`.

| Variável | Padrão | Uso |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/salesdb` | Endereço do banco |
| `DB_USERNAME` | `sales_user` | Usuário do banco |
| `DB_PASSWORD` | `sales_password` | Senha do banco |
| `SPRING_PROFILES_ACTIVE` | vazio | `demo` carrega dados fictícios enquanto não houver vendedores ou produtos cadastrados |

</details>

## Testes

```bash
./mvnw verify
```

O comando executa os testes unitários e de integração e gera o relatório de cobertura em `target/site/jacoco/index.html`. Os testes em PostgreSQL usam Testcontainers e são ignorados quando não há Docker.

A cada push, o GitHub Actions executa todos os testes, inclusive os de PostgreSQL. Ele também sobe a aplicação com Docker Compose e confere se os dois relatórios respondem com os dados de demonstração.

## Limitações e próximos passos

A API ainda não tem autenticação, por isso a demo aceita cadastros, correções e cancelamentos de qualquer visitante. O histórico também não identifica quem fez cada alteração. Os próximos passos planejados são:

- desativar vendedores e produtos, para que não apareçam em vendas novas;
- exigir login e registrar o autor de cada alteração.
