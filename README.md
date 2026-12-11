# API REST de Loja com Spring Boot

Este projeto expoe o catalogo e o checkout como uma API REST. Os dados ficam em memoria; nao ha banco de dados. O codigo Java continua reunido em um unico arquivo, `Main.java`.

## Requisitos

- JDK 17 ou superior.
- Maven 3.6.3 ou superior.

Confira as ferramentas no PowerShell:

```powershell
java -version
mvn -version
```

## Executar a API

Na pasta do projeto, inicie o servidor:

```powershell
mvn spring-boot:run
```

Quando iniciar, a API fica disponivel em `http://localhost:8080`.

## Swagger UI

Com a API em execucao, abra `http://localhost:8080/swagger-ui/index.html` no navegador. A interface permite consultar os endpoints e enviar requisicoes de teste.

A especificacao OpenAPI em JSON fica disponivel em `http://localhost:8080/v3/api-docs`.

## Testes

Execute os testes automatizados com:

```powershell
mvn test
```

Eles verificam a listagem de produtos, a documentacao OpenAPI, uma compra com Pix e a resposta para produto inexistente.

## Endpoints

### Listar produtos

```http
GET http://localhost:8080/api/produtos
```

Retorna o catalogo com nome e preco de cada produto.

### Finalizar uma compra

```http
POST http://localhost:8080/api/compras
Content-Type: application/json
```

Corpo da requisicao:

```json
{
  "produto": "Monitor",
  "formaPagamento": "PIX"
}
```

Use `PIX` ou `CARTAO_CREDITO` como forma de pagamento. A resposta inclui o preco original e o total calculado. Um produto desconhecido retorna HTTP 404; dados invalidos retornam HTTP 400.

Exemplo para testar no PowerShell:

```powershell
Invoke-RestMethod -Uri 'http://localhost:8080/api/produtos'

Invoke-RestMethod `
  -Method Post `
  -Uri 'http://localhost:8080/api/compras' `
  -ContentType 'application/json' `
  -Body '{"produto":"Monitor","formaPagamento":"PIX"}'
```

Os precos do catalogo sao ilustrativos. Pix aplica 5% de desconto e cartao acrescenta 2% de taxa.

## Padroes de projeto

Os exemplos estao como tipos internos de `Main.java`:

- **Singleton — `ConfiguracaoLoja`:** um `enum` com a instancia unica `INSTANCE`.
- **Strategy — `FormaPagamento`:** `PagamentoPix` e `PagamentoCartaoCredito` implementam calculos diferentes. O Spring fornece as estrategias ao checkout.
- **Facade — `CheckoutFacade`:** procura o produto, escolhe a estrategia e monta a resposta da compra; o controller delega o trabalho a essa fachada.




##

### Desenvolvedor: Leanderson Viana
