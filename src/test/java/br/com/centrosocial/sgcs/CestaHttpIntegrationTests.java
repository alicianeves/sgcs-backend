package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.CestaRepository;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import br.com.centrosocial.sgcs.Service.AuthService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class CestaHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired CestaRepository cestaRepository;
    @Autowired JdbcTemplate jdbcTemplate;
    @PersistenceContext EntityManager entityManager;

    private String adminToken;
    private Produto arroz;
    private Produto feijao;

    @BeforeEach
    void preparar() {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin-cesta@sgcs.test", "admin-cesta", "senhaAdmin123"));
        adminToken = autenticar("admin-cesta", "senhaAdmin123");
        arroz = produto("Arroz", new BigDecimal("5"), UnidadeMedida.KG);
        feijao = produto("Feijão", BigDecimal.ONE, UnidadeMedida.KG);
    }

    @Test
    void deveExecutarCrudSemPermitirAlterarClassificacao() throws Exception {
        long id = cadastrar(cadastro("MENSAL", "M", null, List.of(
                item(arroz.getId(), 1), item(feijao.getId(), 2))), adminToken);

        mockMvc.perform(get("/api/cestas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identificacao").value("Cesta M"))
                .andExpect(jsonPath("$.identificacaoAnterior").doesNotExist())
                .andExpect(jsonPath("$.modalidade").value("MENSAL"))
                .andExpect(jsonPath("$.tamanho").value("M"))
                .andExpect(jsonPath("$.subtipo").doesNotExist())
                .andExpect(jsonPath("$.totalItensPorCesta").value(3))
                .andExpect(jsonPath("$.totalUnidadesPrevistas").doesNotExist())
                .andExpect(jsonPath("$.itens[0].quantidadePorCesta").value(1))
                .andExpect(jsonPath("$.itens[0].quantidadePrevista").doesNotExist())
                .andExpect(jsonPath("$.itens[0].condicionadoDisponibilidade").doesNotExist());

        jdbcTemplate.update("update item_cesta_basica set condicionado_disponibilidade = true where cesta_id = ?", id);
        entityManager.clear();
        Map<String, Object> atualizacao = atualizacao(List.of(item(arroz.getId(), 4)));
        atualizacao.put("descricao", "  Nova   descrição  ");
        mockMvc.perform(put("/api/cestas/{id}", id).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(atualizacao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.identificacao").value("Cesta M"))
                .andExpect(jsonPath("$.descricao").value("Nova descrição"))
                .andExpect(jsonPath("$.totalItensPorCesta").value(4));
        assertEquals(Boolean.TRUE, jdbcTemplate.queryForObject(
                "select condicionado_disponibilidade from item_cesta_basica where cesta_id = ?",
                Boolean.class, id));

        mockMvc.perform(patch("/api/cestas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        LocalDateTime inativacao = cestaRepository.findById(id).orElseThrow().getDataInativacao();
        assertNotNull(inativacao);
        assertFalse(cestaRepository.findById(id).orElseThrow().isStatus());
        mockMvc.perform(patch("/api/cestas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(inativacao, cestaRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(patch("/api/cestas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/cestas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(cestaRepository.existsById(id));
    }

    @Test
    void deveGerarOsCincoNomesDeClassificacao() throws Exception {
        long p = cadastrar(cadastro("MENSAL", "P", null, List.of(item(arroz.getId(), 1))), adminToken);
        long m = cadastrar(cadastro("MENSAL", "M", null, List.of(item(arroz.getId(), 1))), adminToken);
        long g = cadastrar(cadastro("MENSAL", "G", null, List.of(item(arroz.getId(), 1))), adminToken);
        long padrao = cadastrar(cadastro("EMERGENCIAL", null, "PADRAO",
                List.of(item(arroz.getId(), 1))), adminToken);
        long duas = cadastrar(cadastro("EMERGENCIAL", null, "DUAS_PESSOAS",
                List.of(item(arroz.getId(), 1))), adminToken);

        assertNome(p, "Cesta P");
        assertNome(m, "Cesta M");
        assertNome(g, "Cesta G");
        assertNome(padrao, "Cesta Emergencial");
        assertNome(duas, "Cesta Emergencial 2 Pessoas");
    }

    @Test
    void devePermitirHistoricosInativosEBloquearDuplicidadeAtiva() throws Exception {
        long antiga = cadastrar(cadastro("MENSAL", "P", null,
                List.of(item(arroz.getId(), 1))), adminToken);
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("MENSAL", "P", null, List.of(item(feijao.getId(), 1))))))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/cestas/{id}/inativar", antiga).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        long atual = cadastrar(cadastro("MENSAL", "P", null,
                List.of(item(feijao.getId(), 1))), adminToken);
        mockMvc.perform(patch("/api/cestas/{id}/reativar", antiga).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());
        mockMvc.perform(patch("/api/cestas/{id}/inativar", atual).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/cestas?modalidade=MENSAL&tamanho=P&status=false")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void deveValidarClassificacaoComposicaoEProdutos() throws Exception {
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("MENSAL", null, null, List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("MENSAL", "P", "PADRAO", List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, null, List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", "P", "PADRAO", List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, "PADRAO", List.of()))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, "PADRAO",
                                List.of(item(arroz.getId(), 1), item(arroz.getId(), 2))))))
                .andExpect(status().isBadRequest());

        Map<String, Object> campoRemovido = cadastro("EMERGENCIAL", null, "PADRAO",
                List.of(item(arroz.getId(), 1)));
        campoRemovido.put("identificacao", "Nome manual");
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(campoRemovido)))
                .andExpect(status().isBadRequest());

        arroz.setStatus(false);
        arroz.setDataInativacao(LocalDateTime.now());
        produtoRepository.saveAndFlush(arroz);
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, "PADRAO",
                                List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, "PADRAO",
                                List.of(item(999999L, 1))))))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveBuscarEFiltrarPorSubtipo() throws Exception {
        cadastrar(cadastro("EMERGENCIAL", null, "PADRAO",
                List.of(item(arroz.getId(), 1))), adminToken);
        long duas = cadastrar(cadastro("EMERGENCIAL", null, "DUAS_PESSOAS",
                List.of(item(feijao.getId(), 1))), adminToken);

        mockMvc.perform(get("/api/cestas")
                        .param("busca", "2 pessoas")
                        .param("modalidade", "EMERGENCIAL")
                        .param("subtipo", "DUAS_PESSOAS")
                        .param("status", "true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(duas))
                .andExpect(jsonPath("$[0].subtipo").value("DUAS_PESSOAS"));
    }

    @Test
    void deveBloquearReativacaoComProdutoInativoEPreservarItemHistorico() throws Exception {
        long id = cadastrar(cadastro("EMERGENCIAL", null, "PADRAO",
                List.of(item(arroz.getId(), 1))), adminToken);
        mockMvc.perform(patch("/api/cestas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        arroz.setStatus(false);
        arroz.setDataInativacao(LocalDateTime.now());
        produtoRepository.saveAndFlush(arroz);

        mockMvc.perform(get("/api/cestas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].produtoAtivo").value(false));
        mockMvc.perform(patch("/api/cestas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deveAplicarPermissoes() throws Exception {
        mockMvc.perform(get("/api/cestas")).andExpect(status().isUnauthorized());
        cadastrarUsuario("Professora", "11144477735", "prof-cesta", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);
        String professor = autenticar("prof-cesta", "senhaProf123");
        mockMvc.perform(get("/api/cestas").header("Authorization", bearer(professor)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/cestas").header("Authorization", bearer(professor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(cadastro("EMERGENCIAL", null, "PADRAO",
                                List.of(item(arroz.getId(), 1))))))
                .andExpect(status().isForbidden());
    }

    private void assertNome(long id, String nome) throws Exception {
        mockMvc.perform(get("/api/cestas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.identificacao").value(nome));
    }

    private Produto produto(String nome, BigDecimal quantidade, UnidadeMedida unidade) {
        Produto produto = new Produto();
        produto.setNome(nome);
        produto.setCategoria(CategoriaProduto.ALIMENTOS);
        produto.setTipoEmbalagem(TipoEmbalagem.PACOTE);
        produto.setQuantidade(quantidade);
        produto.setUnidadeMedida(unidade);
        produto.setChaveIdentificacao(nome.toLowerCase() + "|PACOTE||" + quantidade + "|" + unidade);
        produto.setStatus(true);
        produto.setDataCriacao(LocalDateTime.now());
        return produtoRepository.saveAndFlush(produto);
    }

    private long cadastrar(Map<String, Object> dados, String token) throws Exception {
        String response = mockMvc.perform(post("/api/cestas").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Map<String, Object> cadastro(String modalidade, String tamanho, String subtipo,
                                         List<Map<String, Object>> itens) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("modalidade", modalidade);
        dados.put("tamanho", tamanho);
        dados.put("subtipo", subtipo);
        dados.put("descricao", "Descrição do modelo");
        dados.put("observacoes", "Orientação operacional");
        dados.put("itens", itens);
        return dados;
    }

    private Map<String, Object> atualizacao(List<Map<String, Object>> itens) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("descricao", "Descrição atualizada");
        dados.put("observacoes", "Orientação atualizada");
        dados.put("itens", itens);
        return dados;
    }

    private Map<String, Object> item(Long produtoId, int quantidade) {
        return Map.of("produtoId", produtoId, "quantidadePorCesta", quantidade);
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
        mockMvc.perform(post("/api/pessoas/fisicas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated());
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object value) { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
}
