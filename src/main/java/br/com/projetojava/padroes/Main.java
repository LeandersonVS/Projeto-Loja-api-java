package br.com.projetojava.padroes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(
        title = "API da Loja Java",
        version = "1.0",
        description = "Catalogo de produtos e finalizacao de compras."))
public class Main {
    public static void main(String[] args) {
        SpringApplication.run(Main.class, args);
    }

    public enum ConfiguracaoLoja {
        INSTANCE;

        private final String nomeLoja = "Loja Java";

        public String getNomeLoja() {
            return nomeLoja;
        }
    }

    public record Produto(String nome, BigDecimal preco) {
    }

    public record CompraRequest(String produto, String formaPagamento) {
    }

    public record CompraResponse(
            String loja,
            String produto,
            BigDecimal precoOriginal,
            String formaPagamento,
            BigDecimal total) {
    }

    public interface FormaPagamento {
        String getCodigo();

        String getNome();

        BigDecimal calcularValorFinal(BigDecimal valor);
    }

    @Component
    public static class PagamentoPix implements FormaPagamento {
        private static final BigDecimal FATOR_DESCONTO = new BigDecimal("0.95");

        @Override
        public String getCodigo() {
            return "PIX";
        }

        @Override
        public String getNome() {
            return "Pix (5% de desconto)";
        }

        @Override
        public BigDecimal calcularValorFinal(BigDecimal valor) {
            return valor.multiply(FATOR_DESCONTO).setScale(2, RoundingMode.HALF_UP);
        }
    }

    @Component
    public static class PagamentoCartaoCredito implements FormaPagamento {
        private static final BigDecimal FATOR_TAXA = new BigDecimal("1.02");

        @Override
        public String getCodigo() {
            return "CARTAO_CREDITO";
        }

        @Override
        public String getNome() {
            return "Cartao de credito (2% de taxa)";
        }

        @Override
        public BigDecimal calcularValorFinal(BigDecimal valor) {
            return valor.multiply(FATOR_TAXA).setScale(2, RoundingMode.HALF_UP);
        }
    }

    @Component
    public static class CatalogoProdutos {
        private final List<Produto> produtos = List.of(
                new Produto("Teclado mecanico", new BigDecimal("350.00")),
                new Produto("Monitor", new BigDecimal("1299.90")),
                new Produto("Notebook", new BigDecimal("3499.90")),
                new Produto("PlayStation 5", new BigDecimal("3999.90")),
                new Produto("Controle PlayStation", new BigDecimal("449.90")),
                new Produto("GTA VI", new BigDecimal("349.90")),
                new Produto("MacBook", new BigDecimal("9999.90")));

        public List<Produto> listar() {
            return produtos;
        }

        public Produto buscarPorNome(String nome) {
            return produtos.stream()
                    .filter(produto -> produto.nome().equalsIgnoreCase(nome.trim()))
                    .findFirst()
                    .orElseThrow(() -> new ProdutoNaoEncontradoException(
                            "Produto nao encontrado: " + nome));
        }
    }

    @Service
    public static class CheckoutFacade {
        private final CatalogoProdutos catalogo;
        private final Map<String, FormaPagamento> formasPagamento;

        public CheckoutFacade(
                CatalogoProdutos catalogo,
                List<FormaPagamento> estrategias) {
            this.catalogo = catalogo;
            Map<String, FormaPagamento> formas = new HashMap<>();
            for (FormaPagamento estrategia : estrategias) {
                formas.put(estrategia.getCodigo(), estrategia);
            }
            this.formasPagamento = Map.copyOf(formas);
        }

        public CompraResponse finalizarCompra(CompraRequest request) {
            if (request == null
                    || request.produto() == null
                    || request.produto().isBlank()) {
                throw new IllegalArgumentException("Informe o nome do produto.");
            }
            if (request.formaPagamento() == null
                    || request.formaPagamento().isBlank()) {
                throw new IllegalArgumentException("Informe a forma de pagamento.");
            }

            Produto produto = catalogo.buscarPorNome(request.produto());
            String codigoPagamento = request.formaPagamento()
                    .trim()
                    .toUpperCase(Locale.ROOT);
            FormaPagamento formaPagamento = formasPagamento.get(codigoPagamento);
            if (formaPagamento == null) {
                throw new IllegalArgumentException(
                        "Forma de pagamento invalida. Use PIX ou CARTAO_CREDITO.");
            }

            BigDecimal total = formaPagamento.calcularValorFinal(produto.preco());
            return new CompraResponse(
                    ConfiguracaoLoja.INSTANCE.getNomeLoja(),
                    produto.nome(),
                    produto.preco(),
                    formaPagamento.getNome(),
                    total);
        }
    }

    @RestController
    @RequestMapping("/api")
    @Tag(name = "Loja", description = "Consulta de produtos e checkout")
    public static class LojaController {
        private final CatalogoProdutos catalogo;
        private final CheckoutFacade checkout;

        public LojaController(CatalogoProdutos catalogo, CheckoutFacade checkout) {
            this.catalogo = catalogo;
            this.checkout = checkout;
        }

        @GetMapping("/produtos")
        public List<Produto> listarProdutos() {
            return catalogo.listar();
        }

        @PostMapping("/compras")
        public CompraResponse finalizarCompra(@RequestBody CompraRequest request) {
            return checkout.finalizarCompra(request);
        }
    }

    @RestControllerAdvice
    public static class ApiExceptionHandler {
        @ExceptionHandler(ProdutoNaoEncontradoException.class)
        public ResponseEntity<Map<String, String>> produtoNaoEncontrado(
                ProdutoNaoEncontradoException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("erro", exception.getMessage()));
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, String>> requisicaoInvalida(
                IllegalArgumentException exception) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erro", exception.getMessage()));
        }
    }

    public static class ProdutoNaoEncontradoException extends RuntimeException {
        public ProdutoNaoEncontradoException(String mensagem) {
            super(mensagem);
        }
    }
}
