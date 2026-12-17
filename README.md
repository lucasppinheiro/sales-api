# Sales API

[![CI](https://github.com/lucasppinheiro/sales-api/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/lucasppinheiro/sales-api/actions/workflows/ci.yml)

Quanto cada vendedor vendeu em um período, e qual foi a média por dia? A Sales API registra, corrige e cancela vendas sem perder o histórico, e responde a essa pergunta com uma única consulta.

**[Abrir a demo no Swagger](https://sales-api-production-70b4e5a1.up.railway.app/swagger-ui/index.html)** · [Ver um resumo pronto](https://sales-api-production-70b4e5a1.up.railway.app/api/v1/vendors/summary?startDate=2026-10-01&endDate=2026-12-15)

> A demo usa hospedagem gratuita, que desliga após um tempo sem acesso. A primeira abertura pode levar alguns segundos; depois disso, responde normalmente. Se ela não abrir, use o [endereço reserva](https://sales-api-p2u8.onrender.com/swagger-ui/index.html), que demora cerca de um minuto. Todos os dados são fictícios.

![Documentação da API no Swagger UI, com os endpoints de vendas e de vendedores](docs/swagger-ui.png)

## O que a API faz

| Método | Rota | Descrição |
| --- | --- | --- |
| `POST` | `/api/v1/sales` | Registra uma venda |
| `GET` | `/api/v1/sales` | Lista vendas com filtros e paginação |
| `GET` | `/api/v1/sales/{id}` | Consulta uma venda |
| `PUT` | `/api/v1/sales/{id}` | Corrige uma venda |
| `POST` | `/api/v1/sales/{id}/cancel` | Cancela uma venda, com motivo |
| `GET` | `/api/v1/sales/{id}/history` | Mostra o que mudou em uma venda |
| `GET` | `/api/v1/vendors/summary?startDate=AAAA-MM-DD&endDate=AAAA-MM-DD` | Resume as vendas por vendedor |
| `GET` | `/actuator/health` | Verifica a saúde da aplicação |

A listagem aceita `startDate`, `endDate`, `sellerId`, `status` (`ACTIVE` ou `CANCELLED`), `page` e `size`, todos opcionais. Por exemplo, as vendas de novembro do vendedor 1:

```text
GET /api/v1/sales?startDate=2026-11-01&endDate=2026-11-30&sellerId=1
```

Exemplo de item do resumo:

```json
{
  "sellerId": 3,
  "sellerName": "Carla Souza Lima",
  "totalSales": 18545.50,
  "dailyAverageSales": 244.02
}
```

### Regras de negócio

- A data da venda é obrigatória e não pode estar no futuro.
- O valor deve ser positivo, com no máximo duas casas decimais.
- O vendedor precisa de identificador e de nome com até 120 caracteres.
- Corrigir ou cancelar uma venda guarda os dados anteriores no histórico.
- O cancelamento exige um motivo. A venda cancelada continua disponível para consulta, mas não pode mais ser alterada.
- O resumo ignora vendas canceladas.
- A listagem traz as vendas mais recentes primeiro, com 20 por página e no máximo 100.
- O resumo agrupa pelo identificador do vendedor e exibe o nome da última venda ativa registrada.
- A média diária considera todos os dias do período, inclusive os sem venda.
- A data final do resumo não pode ser anterior à inicial.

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

### Decisões técnicas

| Decisão | Motivo |
| --- | --- |
| `BigDecimal` e `NUMERIC(15,2)` para valores | Evita os erros de arredondamento de `double` em dinheiro |
| Soma e agrupamento feitos no banco | A API não precisa carregar todas as vendas do período na memória |
| Agrupar pelo identificador, não pelo nome | Uma correção no nome não divide o vendedor em duas linhas |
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
  -d '{"saleDate":"2026-12-10","value":1200.50,"sellerId":1,"sellerName":"Ana Ribeiro"}'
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
| `SPRING_PROFILES_ACTIVE` | vazio | `demo` carrega vendas fictícias se a tabela estiver vazia |

</details>

## Testes

```bash
./mvnw verify
```

O comando executa os testes unitários e de integração e gera o relatório de cobertura em `target/site/jacoco/index.html`. Os testes em PostgreSQL usam Testcontainers e são ignorados quando não há Docker.

A cada push, o GitHub Actions executa todos os testes, inclusive os de PostgreSQL. Ele também sobe a aplicação com Docker Compose e confere se o resumo responde com os dados de demonstração.

## Limitações e próximos passos

A API ainda não tem autenticação, por isso a demo aceita registros, correções e cancelamentos de qualquer visitante. O histórico também não identifica quem fez cada alteração. Os próximos passos planejados são:

- separar vendedores, produtos e itens da venda em tabelas próprias;
- exigir login e registrar o autor de cada alteração.
