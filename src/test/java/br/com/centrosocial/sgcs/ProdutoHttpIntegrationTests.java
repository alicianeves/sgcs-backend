package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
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
class ProdutoHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired ProdutoRepository produtoRepository;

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
        long id = cadastrar(produto("  Arroz  ", CategoriaProduto.ALIMENTOS, TipoEmbalagem.PACOTE,
                null, new BigDecimal("5"), UnidadeMedida.KG, "  Arroz tipo 1  "), adminToken);

        mockMvc.perform(get("/api/produtos/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Arroz"))
                .andExpect(jsonPath("$.categoria").value("ALIMENTOS"))
                .andExpect(jsonPath("$.tipoEmbalagem").value("PACOTE"))
                .andExpect(jsonPath("$.quantidade").value(5))
                .andExpect(jsonPath("$.unidadeMedida").value("KG"))
                .andExpect(jsonPath("$.descricao").value("Arroz tipo 1"))
                .andExpect(jsonPath("$.status").value(true));

        mockMvc.perform(put("/api/produtos/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Arroz integral", CategoriaProduto.ALIMENTOS, TipoEmbalagem.SACO,
                                null, null, null, " "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.tipoEmbalagem").value("SACO"))
                .andExpect(jsonPath("$.quantidade").doesNotExist())
                .andExpect(jsonPath("$.descricao").doesNotExist());

        mockMvc.perform(patch("/api/produtos/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Produto inativo = produtoRepository.findById(id).orElseThrow();
        LocalDateTime dataInativacao = inativo.getDataInativacao();
        assertFalse(inativo.isStatus());
        assertNotNull(dataInativacao);

        mockMvc.perform(patch("/api/produtos/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(dataInativacao, produtoRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(delete("/api/produtos/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(produtoRepository.existsById(id));

        mockMvc.perform(patch("/api/produtos/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/produtos/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Produto reativado = produtoRepository.findById(id).orElseThrow();
        assertTrue(reativado.isStatus());
        assertNull(reativado.getDataInativacao());
    }

    @Test
    void devePermitirApresentacoesDiferentesERecusarMedidasEquivalentes() throws Exception {
        long existenteId = cadastrar(produto("Arroz", CategoriaProduto.ALIMENTOS, TipoEmbalagem.PACOTE,
                null, new BigDecimal("1"), UnidadeMedida.KG, null), adminToken);
        cadastrar(produto("Arroz", CategoriaProduto.ALIMENTOS, TipoEmbalagem.PACOTE,
                null, new BigDecimal("5"), UnidadeMedida.KG, null), adminToken);
        cadastrar(produto("Arroz", CategoriaProduto.OUTROS, TipoEmbalagem.SACO,
                null, new BigDecimal("1"), UnidadeMedida.KG, null), adminToken);

        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("  ARROZ ", CategoriaProduto.HIGIENE_PESSOAL, TipoEmbalagem.PACOTE,
                                null, new BigDecimal("1000"), UnidadeMedida.G, "Outra descrição"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Este produto já está cadastrado com a mesma apresentação."))
                .andExpect(jsonPath("$.produtoExistenteId").value(existenteId));

        long oleoId = cadastrar(produto("Óleo", CategoriaProduto.ALIMENTOS, TipoEmbalagem.GARRAFA,
                null, new BigDecimal("1"), UnidadeMedida.L, null), adminToken);
        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("óleo", CategoriaProduto.OUTROS, TipoEmbalagem.GARRAFA,
                                null, new BigDecimal("1000.000"), UnidadeMedida.ML, null))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.produtoExistenteId").value(oleoId));
    }

    @Test
    void deveNormalizarEmbalagemOutraEValidarCamposCondicionais() throws Exception {
        long id = cadastrar(produto("Kit", CategoriaProduto.OUTROS, TipoEmbalagem.OUTRA,
                "  Cesto   artesanal  ", null, null, null), adminToken);
        assertEquals("Cesto artesanal", produtoRepository.findById(id).orElseThrow().getEmbalagemOutra());

        mockMvc.perform(post("/api/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Outro kit", CategoriaProduto.OUTROS, TipoEmbalagem.OUTRA,
                                " ", null, null, null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Feijão", CategoriaProduto.ALIMENTOS, TipoEmbalagem.PACOTE,
                                null, BigDecimal.ONE, null, null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Sabonete", CategoriaProduto.HIGIENE_PESSOAL, TipoEmbalagem.UNIDADE,
                                null, new BigDecimal("1.5"), UnidadeMedida.UNIDADE, null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/produtos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Inválido", null, null, null, null, null, null))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveBuscarFiltrarCategoriaSituacaoEOrdenar() throws Exception {
        long sabaoId = cadastrar(produto("Sabão", CategoriaProduto.LIMPEZA_DOMESTICA, TipoEmbalagem.PACOTE,
                null, new BigDecimal("1"), UnidadeMedida.KG, null), adminToken);
        long arrozId = cadastrar(produto("Arroz", CategoriaProduto.ALIMENTOS, TipoEmbalagem.PACOTE,
                null, new BigDecimal("5"), UnidadeMedida.KG, null), adminToken);
        mockMvc.perform(patch("/api/produtos/{id}/inativar", sabaoId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/produtos?categoria=ALIMENTOS&status=true&busca=RRO")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(arrozId))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/produtos?status=false").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(sabaoId));
    }

    @Test
    void deveManterProdutoLegadoConsultavel() throws Exception {
        Produto legado = new Produto();
        legado.setNome("Produto anterior");
        legado.setDescricao(null);
        legado.setChaveIdentificacao("LEGADO:TESTE");
        legado.setStatus(true);
        legado.setDataCriacao(LocalDateTime.now());
        legado = produtoRepository.saveAndFlush(legado);

        mockMvc.perform(get("/api/produtos/{id}", legado.getId()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria").doesNotExist())
                .andExpect(jsonPath("$.tipoEmbalagem").doesNotExist());

        cadastrar(produto("Produto anterior", CategoriaProduto.OUTROS, TipoEmbalagem.SEM_EMBALAGEM,
                null, null, null, null), adminToken);
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/produtos")).andExpect(status().isUnauthorized());

        cadastrarUsuario("Gestora", "11144477735", "gestora-prod", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colaborador-prod", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "professor-prod", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        cadastrar(produto("Produto gestão", CategoriaProduto.OUTROS, TipoEmbalagem.UNIDADE,
                null, null, null, null), autenticar("gestora-prod", "senhaGestora123"));
        cadastrar(produto("Produto colaborador", CategoriaProduto.OUTROS, TipoEmbalagem.UNIDADE,
                null, null, null, null), autenticar("colaborador-prod", "senhaColab123"));
        String professorToken = autenticar("professor-prod", "senhaProf123");

        mockMvc.perform(get("/api/produtos").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/produtos").header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Produto professor", CategoriaProduto.OUTROS,
                                TipoEmbalagem.UNIDADE, null, null, null, null))))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(Map<String, Object> dados, String token) throws Exception {
        String response = mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Map<String, Object> produto(String nome, CategoriaProduto categoria, TipoEmbalagem embalagem,
                                        String embalagemOutra, BigDecimal quantidade, UnidadeMedida unidade,
                                        String descricao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome);
        dados.put("categoria", categoria);
        dados.put("tipoEmbalagem", embalagem);
        dados.put("embalagemOutra", embalagemOutra);
        dados.put("quantidade", quantidade);
        dados.put("unidadeMedida", unidade);
        dados.put("descricao", descricao);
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
