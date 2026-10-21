package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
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
        long id = cadastrar("  Arroz  ", "  Pacote de 5 kg  ", adminToken);

        mockMvc.perform(get("/api/produtos/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Arroz"))
                .andExpect(jsonPath("$.descricao").value("Pacote de 5 kg"))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.dataCriacao").isNotEmpty())
                .andExpect(jsonPath("$.dataInativacao").doesNotExist());

        mockMvc.perform(put("/api/produtos/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Arroz integral", " "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Arroz integral"))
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
    void deveBuscarFiltrarEOrdenarPorNome() throws Exception {
        long feijaoId = cadastrar("Feijão", null, adminToken);
        long acucarId = cadastrar("Açúcar", "Refinado", adminToken);
        mockMvc.perform(patch("/api/produtos/{id}/inativar", feijaoId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/produtos").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(acucarId))
                .andExpect(jsonPath("$[1].id").value(feijaoId));
        mockMvc.perform(get("/api/produtos?busca=ÇÚC&status=true").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Açúcar"));
        mockMvc.perform(get("/api/produtos?status=false").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(feijaoId));
    }

    @Test
    void deveValidarCamposUnicidadeInclusiveComInativosEIdsInexistentes() throws Exception {
        long arrozId = cadastrar("Arroz", null, adminToken);
        mockMvc.perform(patch("/api/produtos/{id}/inativar", arrozId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto(" arroz ", null))))
                .andExpect(status().isConflict());

        long feijaoId = cadastrar("Feijão", null, adminToken);
        mockMvc.perform(put("/api/produtos/{id}", feijaoId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("ARROZ", null))))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto(" ", null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Nome válido", "x".repeat(501)))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/produtos/999999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/produtos")).andExpect(status().isUnauthorized());

        cadastrarUsuario("Gestora", "11144477735", "gestora-prod", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colaborador-prod", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "professor-prod", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        cadastrar("Produto da gestão", null, autenticar("gestora-prod", "senhaGestora123"));
        cadastrar("Produto do colaborador", null, autenticar("colaborador-prod", "senhaColab123"));
        String professorToken = autenticar("professor-prod", "senhaProf123");

        mockMvc.perform(get("/api/produtos").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto("Produto do professor", null))))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(String nome, String descricao, String token) throws Exception {
        String response = mockMvc.perform(post("/api/produtos")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(produto(nome, descricao))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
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

    private Map<String, Object> produto(String nome, String descricao) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome);
        dados.put("descricao", descricao);
        return dados;
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object value) { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
}
