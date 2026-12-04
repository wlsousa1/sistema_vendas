# Sistema de Vendas — API REST

Projeto da **AV2 — Projeto Back-end** (Unidade Curricular API RESTful, SENAI).

API REST em **Java 21 + Spring Boot 4.2** para uma loja que vende produtos de informática: cadastro de usuários com perfis de acesso, catálogo de produtos com estoque e registro de vendas com itens, baixa e devolução de estoque.

## 1. Tema e objetivo

**Tema:** Sistema de vendas (entidades `Usuario`, `Produto` e `Venda`).

**Objetivo:** permitir que a loja controle quem vende (usuários ADMIN e VENDEDOR), o que vende (produtos e estoque) e o que foi vendido (vendas e itens). O estoque deve ficar sempre correto: a venda baixa o estoque, e o cancelamento ou a exclusão o devolvem.

## 2. Tecnologias

| Item | Uso |
|---|---|
| Java 21, Spring Boot 4.2.0 | Base da aplicação |
| Spring Web MVC | Controllers REST |
| Spring Data JPA (Hibernate) | Persistência |
| Bean Validation | Validação dos campos |
| Spring Security | HTTP Basic, BCrypt, perfis ADMIN e VENDEDOR |
| springdoc-openapi 3.2.1 | Swagger UI |
| MySQL 8 (perfil `dev`) e H2 (perfil `test`) | Banco de dados |
| JUnit 5 + MockMvc | 30 testes de integração |

## 3. Como executar

Pré-requisitos: JDK 21 e, no perfil `dev`, um MySQL rodando em `localhost:3306`.

```powershell
# MySQL (padrão): o banco sistema_vendas é criado sozinho na primeira execução
.\mvnw.cmd spring-boot:run
```

```powershell
# H2 em memória (sem MySQL)
$env:PERFIL="test"; .\mvnw.cmd spring-boot:run
```

Usuário e senha do MySQL: variáveis `DB_USERNAME` (padrão `root`) e `DB_PASSWORD` (padrão vazio). Para usar outra senha:

```powershell
$env:DB_PASSWORD="sua_senha"; .\mvnw.cmd spring-boot:run
```

| Endereço | O que é |
|---|---|
| http://localhost:8080/swagger-ui.html | Documentação Swagger (botão **Authorize** para fazer login) |
| http://localhost:8080/h2-console | Console do H2, só no perfil `test` (JDBC URL `jdbc:h2:mem:sistema_vendas`, usuário `sa`) |

Para rodar os testes automatizados: `.\mvnw.cmd test`

### Usuários de teste (criados na primeira execução)

| E-mail | Senha | Perfil |
|---|---|---|
| admin@vendas.com | admin123 | ADMIN |
| joao@vendas.com | vendedor123 | VENDEDOR |
| maria@vendas.com | vendedor123 | VENDEDOR |

A carga inicial (`config/DataLoader.java`) também cria 6 produtos. Ela só roda quando as tabelas estão vazias.

## 4. Entidades e relacionamentos

```mermaid
erDiagram
    USUARIO ||--o{ VENDA : "registra (vendedor)"
    VENDA ||--|{ ITEM_VENDA : "possui"
    PRODUTO ||--o{ ITEM_VENDA : "aparece em"

    USUARIO {
        Long id PK
        String nome
        String email UK
        String senha "hash BCrypt"
        Perfil perfil "ADMIN | VENDEDOR"
        Boolean ativo
        LocalDateTime dataCadastro
    }
    PRODUTO {
        Long id PK
        String codigo UK
        String nome
        String descricao
        BigDecimal preco
        Integer quantidadeEstoque
        Boolean ativo
        LocalDateTime dataCadastro
        Long versao "controle de concorrência"
    }
    VENDA {
        Long id PK
        LocalDateTime dataHora
        String nomeCliente
        FormaPagamento formaPagamento
        StatusVenda status "CONCLUIDA | CANCELADA"
        BigDecimal subtotal
        BigDecimal desconto
        BigDecimal valorTotal
        String observacao
        Long usuario_id FK
    }
    ITEM_VENDA {
        Long id PK
        Long venda_id FK
        Long produto_id FK
        Integer quantidade
        BigDecimal precoUnitario
        BigDecimal subtotal
    }
```

- **Usuario 1:N Venda**: `@OneToMany(mappedBy = "vendedor")` em `Usuario` e `@ManyToOne` em `Venda`. Toda venda pertence ao usuário que a registrou.
- **Venda 1:N ItemVenda**: `@OneToMany(cascade = ALL, orphanRemoval = true)`. Os itens são salvos e apagados junto com a venda.
- **Produto 1:N ItemVenda**: `@ManyToOne` em `ItemVenda`. O item resolve a relação N:N entre Venda e Produto e guarda o preço do momento da venda.
- Os atributos usam `@Column` com `nullable`, `length`, `unique`, `precision` e `scale`.

**Entidade principal de negócio:** `Venda`. As três entidades (`Usuario`, `Produto` e `Venda`) têm o CRUD completo.

## 5. Estrutura do projeto

```
src/main/java/com/willian/sistema_vendas
├── config/            SecurityConfig (segurança), OpenApiConfig (Swagger), DataLoader (carga inicial)
├── controllers/       UsuarioController, ProdutoController, VendaController
│   └── exceptions/    GlobalExceptionHandler (@RestControllerAdvice), StandardError, CampoErro
├── dto/               Requests (entrada, com validação) e Responses (saída, sem a senha)
├── entities/          Usuario, Produto, Venda, ItemVenda
│   └── enums/         Perfil, FormaPagamento, StatusVenda
├── repositories/      Interfaces JpaRepository
└── services/          Regras de negócio e UsuarioDetailsService (login)
    └── exceptions/    RecursoNaoEncontradoException, RegraNegocioException, AcessoNegadoException
```

Responsabilidade de cada camada:

- **Controller:** recebe a requisição, valida o corpo com `@Valid` e devolve um `ResponseEntity` com o status correto. Não tem regra de negócio.
- **Service:** contém as regras de negócio e as transações (`@Transactional`) e converte entidade em DTO.
- **Repository:** faz o acesso ao banco (Spring Data JPA).
- **Entity:** mapeia as tabelas.

A injeção de dependências é feita **pelo construtor** em todas as classes, sem `@Autowired` em atributo.

## 6. Endpoints e permissões

| Método | Endpoint | Descrição | Perfil |
|---|---|---|---|
| GET | `/produtos` | Lista produtos (filtro opcional `?nome=`) | ADMIN, VENDEDOR |
| GET | `/produtos/{id}` | Busca produto por ID | ADMIN, VENDEDOR |
| POST | `/produtos` | Cadastra produto | ADMIN |
| PUT | `/produtos/{id}` | Atualiza produto completo | ADMIN |
| PATCH | `/produtos/{id}` | Atualiza produto parcialmente | ADMIN |
| DELETE | `/produtos/{id}` | Exclui produto (só se nunca foi vendido) | ADMIN |
| GET | `/vendas` | Lista vendas (o VENDEDOR vê só as próprias) | ADMIN, VENDEDOR |
| GET | `/vendas/{id}` | Busca venda por ID | ADMIN, VENDEDOR (dono) |
| POST | `/vendas` | Registra venda (o vendedor é o usuário logado) | ADMIN, VENDEDOR |
| PUT | `/vendas/{id}` | Substitui dados e itens da venda | ADMIN, VENDEDOR (dono) |
| PATCH | `/vendas/{id}` | Atualiza forma de pagamento, cliente, desconto ou observação | ADMIN, VENDEDOR (dono) |
| PATCH | `/vendas/{id}/cancelar` | Cancela a venda e devolve o estoque | ADMIN, VENDEDOR (dono) |
| DELETE | `/vendas/{id}` | Exclui a venda | ADMIN |
| GET | `/usuarios/me` | Dados do usuário logado | ADMIN, VENDEDOR |
| GET | `/usuarios` | Lista usuários | ADMIN |
| GET | `/usuarios/{id}` | Busca usuário por ID | ADMIN |
| POST | `/usuarios` | Cadastra usuário | ADMIN |
| PUT | `/usuarios/{id}` | Atualiza usuário completo | ADMIN |
| PATCH | `/usuarios/{id}` | Atualiza usuário parcialmente (ex.: `{"ativo": false}`) | ADMIN |
| DELETE | `/usuarios/{id}` | Exclui usuário (só se não tiver vendas) | ADMIN |

### Exemplo: registrar uma venda

```http
POST /vendas
Authorization: Basic (joao@vendas.com / vendedor123)
Content-Type: application/json

{
  "formaPagamento": "PIX",
  "nomeCliente": "Carlos Pereira",
  "desconto": 10.00,
  "itens": [
    { "produtoId": 2, "quantidade": 2 },
    { "produtoId": 3, "quantidade": 1 }
  ]
}
```

Resposta `201 Created` (com o cabeçalho `Location: /vendas/{id}`):

```json
{
  "id": 1,
  "dataHora": "2026-12-04T11:54:54",
  "vendedor": { "id": 2, "nome": "João Vendedor" },
  "nomeCliente": "Carlos Pereira",
  "formaPagamento": "PIX",
  "status": "CONCLUIDA",
  "subtotal": 399.70,
  "desconto": 10.00,
  "valorTotal": 389.70,
  "observacao": null,
  "itens": [
    { "produtoId": 2, "produtoCodigo": "MOU-001", "produtoNome": "Mouse sem fio Logitech M280", "quantidade": 2, "precoUnitario": 89.90, "subtotal": 179.80 },
    { "produtoId": 3, "produtoCodigo": "TEC-001", "produtoNome": "Teclado Mecânico Redragon Kumara", "quantidade": 1, "precoUnitario": 219.90, "subtotal": 219.90 }
  ]
}
```

## 7. Regras de negócio

**Venda**
1. A venda precisa ter pelo menos um item, e cada item precisa ter quantidade maior que zero.
2. Só produtos **ativos** podem ser vendidos.
3. Só vende se houver **estoque suficiente**. Ao vender, o estoque é baixado.
4. O preço unitário é **copiado do produto** no momento da venda. Mudar o preço depois não altera vendas antigas.
5. O desconto não pode ser negativo nem maior que o subtotal. `valorTotal = subtotal − desconto`.
6. Se o mesmo produto aparecer duas vezes no pedido, as quantidades são somadas em um item só.
7. Venda **cancelada** não pode ser alterada nem cancelada de novo.
8. Cancelar ou excluir uma venda concluída **devolve os itens ao estoque**. O PUT devolve o estoque dos itens antigos e baixa o dos novos.
9. O VENDEDOR só vê e altera as **próprias** vendas (403 nas dos outros). Só o ADMIN exclui vendas.

**Produto**

10. O código (SKU) é único (sem diferenciar maiúsculas e minúsculas) e é gravado em maiúsculas.
11. Produto que já foi vendido não pode ser excluído, para preservar o histórico. Ele deve ser desativado com `PATCH {"ativo": false}`.
12. Duas vendas simultâneas do mesmo produto não baixam o mesmo estoque duas vezes (`@Version`, controle otimista; o conflito retorna 409).

**Usuário**

13. O e-mail é único e é gravado em minúsculas.
14. A senha é gravada com **BCrypt** e nunca aparece nas respostas.
15. Usuário desativado não consegue se autenticar (401).
16. O ADMIN não pode excluir, desativar nem tirar o perfil ADMIN da própria conta.
17. Usuário com vendas não pode ser excluído; deve ser desativado.

## 8. Validações, erros e códigos HTTP

Todas as respostas de erro seguem o mesmo formato:

```json
{
  "timestamp": "2026-12-04T14:54:55Z",
  "status": 400,
  "erro": "Erro de validação",
  "mensagem": "Um ou mais campos estão inválidos. Verifique a lista 'campos'.",
  "caminho": "/produtos",
  "campos": [
    { "campo": "preco", "mensagem": "O preço é obrigatório" },
    { "campo": "codigo", "mensagem": "O código é obrigatório" }
  ]
}
```

| Código | Quando |
|---|---|
| 200 OK | Busca, PUT, PATCH e cancelamento bem-sucedidos |
| 201 Created | Cadastro (POST), com o cabeçalho `Location` |
| 204 No Content | Exclusão bem-sucedida |
| 400 Bad Request | Campo obrigatório ausente ou inválido, JSON malformado, valor de enum inexistente, ID com tipo errado |
| 401 Unauthorized | Sem login, senha errada ou usuário desativado |
| 403 Forbidden | O perfil não tem permissão, ou a venda é de outro vendedor |
| 404 Not Found | Registro ou endpoint inexistente (`RecursoNaoEncontradoException`) |
| 409 Conflict | Violação de restrição do banco ou edição simultânea |
| 422 Unprocessable Content | Violação de regra de negócio (`RegraNegocioException`) |
| 500 Internal Server Error | Erro inesperado (registrado no log) |

No **PATCH**, os campos não enviados (ou enviados como `null`) são preservados. Os campos enviados passam pelas mesmas validações de tamanho e formato do cadastro.

## 9. Testes

- **Automatizados:** `src/test/java/.../ApiIntegrationTests.java` tem 30 testes que sobem a aplicação com H2 e chamam a API com login HTTP Basic real. Eles cobrem segurança, o CRUD das três entidades, as validações e todas as regras de negócio. Rode com `.\mvnw.cmd test`.
- **Postman:** importe `postman/sistema_vendas.postman_collection.json`. São 39 requisições em 4 pastas (Produtos, Vendas, Usuários, Erros e regras de negócio), já com o login de cada perfil e testes automáticos. A coleção pode ser executada inteira pelo *Runner* e limpa os dados que cria, então pode ser rodada várias vezes.

## 10. Checklist dos requisitos da AV2

| Requisito | Onde está |
|---|---|
| Entidade `Usuario` | `entities/Usuario.java` |
| Outra entidade relacionada a `Usuario` | `Venda` (`@ManyToOne vendedor`); também `Produto` e `ItemVenda` |
| Pelo menos 3 atributos na entidade principal, além do ID | `Venda` tem 9 atributos, além do ID e dos itens |
| `@ManyToOne` / `@OneToMany` | `Usuario`↔`Venda`, `Venda`↔`ItemVenda`, `ItemVenda`→`Produto` |
| `@Column` com restrições | Todas as entidades (`nullable`, `length`, `unique`, `precision`, `scale`) |
| Camadas Entity, Repository, Service e Controller | Pacotes `entities`, `repositories`, `services` e `controllers` |
| Injeção de dependências pelo construtor | Todos os services, controllers e configs |
| CRUD completo (POST, GET, GET/{id}, PUT, PATCH, DELETE) | `/vendas`, `/produtos` e `/usuarios` |
| Campos obrigatórios validados | DTOs com `@NotBlank`, `@NotNull`, `@Size`, `@Email`, `@DecimalMin`… |
| Pelo menos uma regra de negócio | 17 regras (seção 7) |
| PATCH preserva os valores não informados | Métodos `patch` dos services |
| Exceções personalizadas | `RecursoNaoEncontradoException`, `RegraNegocioException`, `AcessoNegadoException` |
| `@RestControllerAdvice` | `controllers/exceptions/GlobalExceptionHandler.java` |
| `ResponseEntity` e status HTTP adequados | Todos os controllers (seção 8) |
| HTTP Basic com usuários do banco | `SecurityConfig` + `UsuarioDetailsService` |
| Senhas com BCrypt | `SecurityConfig.passwordEncoder()` |
| Senha não exposta | DTOs `UsuarioResponse` e `VendedorResumo` não têm o campo |
| Dois perfis com permissões distintas | ADMIN e VENDEDOR (seção 6) |
| Swagger com `@Tag`, `@Operation(summary, description)` e autenticação | Controllers + `OpenApiConfig` (esquema `basicAuth`) |
| MySQL (e H2 nos testes) | `application-dev.properties` e `application-test.properties` |

## 11. Roteiro sugerido para a apresentação parcial (09/12)

1. **Tema e objetivo** (seção 1).
2. **Entidades e relacionamentos:** mostrar o diagrama da seção 4 e as anotações em `Usuario`, `Venda` e `ItemVenda`.
3. **Estrutura e código:** pacotes (seção 5), um controller (`VendaController`), o `VendaService` (regras de estoque) e o `GlobalExceptionHandler`.
4. **Aplicação rodando:** `.\mvnw.cmd spring-boot:run` e mostrar o Swagger.
5. **Postman:** pastas 1 e 2 (cadastro, listar todos, buscar por ID), depois a pasta 4 (erros 400, 404, 422, 401 e 403).
6. **O que falta:** o enunciado pede só o mínimo para 09/12, mas todos os requisitos da entrega final já estão prontos. Para a apresentação final ficam a documentação formal e os diagramas que serão pedidos em Integração de Competências.
