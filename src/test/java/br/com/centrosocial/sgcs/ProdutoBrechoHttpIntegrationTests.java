package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Brecho.ProdutoBrecho;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.ProdutoBrechoRepository;
import br.com.centrosocial.sgcs.Service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProdutoBrechoHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired ProdutoBrechoRepository produtoBrechoRepository;

    private String adminToken;

    @BeforeEach
    void criarAdministrador() {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin@sgcs.test", "admin", "senhaAdmin123"));
        adminToken = autenticar("admin", "senhaAdmin123");
    }

    @Test
    void deveExecutarCrudLogicoCompletoSemExcluirFisicamente() throws Exception {
        long id = cadastrar(produto("  Camiseta   infantil ", "ROUPAS", 10,
                " 8 anos ", "BOM", " Cor   azul ", new BigDecimal("15.00")), adminToken);

        mockMvc.perform(get("/api/brecho/produtos/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Camiseta infantil"))
                .andExpect(jsonPath("$.categoria").value("ROUPAS"))
                .andExpect(jsonPath("$.quantidadeRecebida").value(10))
                .andExpect(jsonPath("$.quantidadeDisponivel").value(10))
                .andExpect(jsonPath("$.disponivel").value(true))
                .andExpect(jsonPath("$.tamanho").value("8 anos"))
                .andExpect(jsonPath("$.descricao").value("Cor azul"))
                .andExpect(jsonPath("$.status").value(true));

        mockMvc.perform(put("/api/brecho/produtos/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Camiseta juvenil", "ROUPAS", 12,
                                " ", null, " ", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.quantidadeDisponivel").value(12))
                .andExpect(jsonPath("$.tamanho").doesNotExist())
                .andExpect(jsonPath("$.descricao").doesNotExist());

        mockMvc.perform(patch("/api/brecho/produtos/{id}/inativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        ProdutoBrecho inativo = produtoBrechoRepository.findById(id).orElseThrow();
        LocalDateTime dataInativacao = inativo.getDataInativacao();
        assertFalse(inativo.isStatus());
        assertNotNull(dataInativacao);

        mockMvc.perform(patch("/api/brecho/produtos/{id}/inativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(dataInativacao, produtoBrechoRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(delete("/api/brecho/produtos/{id}", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(produtoBrechoRepository.existsById(id));

        mockMvc.perform(patch("/api/brecho/produtos/{id}/reativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/brecho/produtos/{id}/reativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        ProdutoBrecho reativado = produtoBrechoRepository.findById(id).orElseThrow();
        assertTrue(reativado.isStatus());
        assertNull(reativado.getDataInativacao());
    }

    @Test
    void devePermitirProdutosIguaisEBuscarComFiltros() throws Exception {
        long primeiro = cadastrar(produto("Vestido", "ROUPAS", 2, "M", "NOVO", null, null), adminToken);
        long segundo = cadastrar(produto("Vestido", "ROUPAS", 2, "M", "NOVO", null, null), adminToken);
        long utilidade = cadastrar(produto("Panela", "UTILIDADES_DOMESTICAS", 1, null,
                "REGULAR", null, new BigDecimal("20")), adminToken);
        assertTrue(primeiro != segundo);

        mockMvc.perform(patch("/api/brecho/produtos/{id}/inativar", utilidade)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/brecho/produtos?busca=EST&categoria=ROUPAS&status=true&disponivel=true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(primeiro))
                .andExpect(jsonPath("$[1].id").value(segundo));
        mockMvc.perform(get("/api/brecho/produtos?status=false")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(utilidade));
    }

    @Test
    void deveValidarCamposObrigatoriosQuantidadeEValor() throws Exception {
        mockMvc.perform(post("/api/brecho/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("", null, 0, null, null, null, null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/brecho/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Casaco", "ROUPAS", -1, null, null, null, null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/brecho/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Casaco", "ROUPAS", 1, null, null, null, BigDecimal.ZERO))))
                .andExpect(status().isBadRequest());

        String fracionado = "{\"nome\":\"Casaco\",\"categoria\":\"ROUPAS\",\"quantidadeRecebida\":1.5}";
        mockMvc.perform(post("/api/brecho/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(fracionado))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar404ParaProdutoInexistente() throws Exception {
        mockMvc.perform(get("/api/brecho/produtos/999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/brecho/produtos")).andExpect(status().isUnauthorized());

        cadastrarUsuario("Gestora", "11144477735", "gestora-brecho", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colaborador-brecho", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "professor-brecho", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        cadastrar(produto("Produto gestão", "OUTROS", 1, null, null, null, null),
                autenticar("gestora-brecho", "senhaGestora123"));
        cadastrar(produto("Produto colaborador", "OUTROS", 1, null, null, null, null),
                autenticar("colaborador-brecho", "senhaColab123"));
        String professorToken = autenticar("professor-brecho", "senhaProf123");

        mockMvc.perform(get("/api/brecho/produtos").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/brecho/produtos").header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Produto professor", "OUTROS", 1, null, null, null, null))))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(Map<String, Object> dados, String token) throws Exception {
        String response = mockMvc.perform(post("/api/brecho/produtos")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Map<String, Object> produto(String nome, String categoria, Integer quantidadeRecebida,
                                        String tamanho, String estadoConservacao, String descricao,
                                        BigDecimal valorSugerido) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome);
        dados.put("categoria", categoria);
        dados.put("quantidadeRecebida", quantidadeRecebida);
        dados.put("tamanho", tamanho);
        dados.put("estadoConservacao", estadoConservacao);
        dados.put("descricao", descricao);
        dados.put("valorSugerido", valorSugerido);
        return dados;
    }

    private void cadastrarUsuario(String nome, String cpf, String usuario, String senha, Perfil perfil) throws Exception {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("telefone", "11999999999");
        dados.put("cep", "01001000");
        dados.put("logradouro", "Rua A");
        dados.put("numero", "1");
        dados.put("bairro", "Centro");
        dados.put("cidade", "São Paulo");
        dados.put("estado", "SP");
        dados.put("nome", nome);
        dados.put("cpf", cpf);
        dados.put("dataNascimento", "1980-01-01");
        dados.put("tipoCadastro", "PESSOA");
        dados.put("usuario", usuario);
        dados.put("senha", senha);
        dados.put("perfil", perfil);
        mockMvc.perform(post("/api/pessoas/fisicas")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dados)))
                .andExpect(status().isCreated());
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object value) { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
}
