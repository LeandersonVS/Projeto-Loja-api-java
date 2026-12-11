package br.com.projetojava.padroes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LojaApiTests {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveListarProdutos() throws Exception {
        mockMvc.perform(get("/api/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[1].nome").value("Monitor"));
    }

    @Test
    void deveExporDocumentacaoOpenApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("API da Loja Java"))
                .andExpect(jsonPath("$.paths['/api/produtos']").exists())
                .andExpect(jsonPath("$.paths['/api/compras']").exists());
    }

    @Test
    void deveFinalizarCompraComPix() throws Exception {
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produto\":\"Monitor\",\"formaPagamento\":\"PIX\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.produto").value("Monitor"))
                .andExpect(jsonPath("$.total").value(1234.91));
    }

    @Test
    void deveRetornarNotFoundParaProdutoInexistente() throws Exception {
        mockMvc.perform(post("/api/compras")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produto\":\"Produto invalido\",\"formaPagamento\":\"PIX\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erro").value("Produto nao encontrado: Produto invalido"));
    }
}
