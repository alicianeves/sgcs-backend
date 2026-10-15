package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Financeiro.TipoDespesa;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.TipoDespesaRepository;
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
class TipoDespesaHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired TipoDespesaRepository tipoDespesaRepository;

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
        long id = cadastrar("  Manutenção  ", "  Reparos prediais  ", adminToken);

        mockMvc.perform(get("/api/tipos-despesa/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Manutenção"))
                .andExpect(jsonPath("$.descricao").value("Reparos prediais"))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.dataCriacao").isNotEmpty())
                .andExpect(jsonPath("$.dataInativacao").doesNotExist());

        mockMvc.perform(put("/api/tipos-despesa/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo("Manutenção predial", " "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Manutenção predial"))
                .andExpect(jsonPath("$.descricao").doesNotExist());

        mockMvc.perform(patch("/api/tipos-despesa/{id}/inativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        TipoDespesa inativo = tipoDespesaRepository.findById(id).orElseThrow();
        LocalDateTime dataInativacao = inativo.getDataInativacao();
        assertFalse(inativo.isStatus());
        assertNotNull(dataInativacao);

        mockMvc.perform(patch("/api/tipos-despesa/{id}/inativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(dataInativacao, tipoDespesaRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(get("/api/tipos-despesa?status=true").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/tipos-despesa?status=false").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(delete("/api/tipos-despesa/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(tipoDespesaRepository.existsById(id));

        mockMvc.perform(patch("/api/tipos-despesa/{id}/reativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/tipos-despesa/{id}/reativar", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        TipoDespesa reativado = tipoDespesaRepository.findById(id).orElseThrow();
        assertTrue(reativado.isStatus());
        assertNull(reativado.getDataInativacao());
    }

    @Test
    void deveBuscarPorNomeFiltrarEOrdenar() throws Exception {
        long zeladoriaId = cadastrar("Zeladoria", null, adminToken);
        long alimentacaoId = cadastrar("Alimentação", "Compra de alimentos", adminToken);

        mockMvc.perform(get("/api/tipos-despesa").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(alimentacaoId))
                .andExpect(jsonPath("$[1].id").value(zeladoriaId));
        mockMvc.perform(get("/api/tipos-despesa?busca=MENTA")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Alimentação"));
    }

    @Test
    void deveValidarCamposUnicidadeERecursosInexistentes() throws Exception {
        long energiaId = cadastrar("Energia", "Conta de luz", adminToken);

        mockMvc.perform(post("/api/tipos-despesa")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo(" energia ", null))))
                .andExpect(status().isConflict());

        long aguaId = cadastrar("Água", null, adminToken);
        mockMvc.perform(put("/api/tipos-despesa/{id}", aguaId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo("ENERGIA", null))))
                .andExpect(status().isConflict());
        assertEquals("Energia", tipoDespesaRepository.findById(energiaId).orElseThrow().getNome());

        mockMvc.perform(post("/api/tipos-despesa")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo(" ", null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/tipos-despesa")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo("Nome válido", "x".repeat(501)))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/tipos-despesa/999999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/tipos-despesa")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/tipos-despesa").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        cadastrarUsuario("Gestora", "11144477735", "gestora", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colaborador", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "professor", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        String gestorToken = autenticar("gestora", "senhaGestora123");
        String colaboradorToken = autenticar("colaborador", "senhaColab123");
        String professorToken = autenticar("professor", "senhaProf123");

        cadastrar("Tipo da gestão", null, gestorToken);
        cadastrar("Tipo do colaborador", null, colaboradorToken);
        mockMvc.perform(get("/api/tipos-despesa").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/tipos-despesa")
                        .header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo("Tipo do professor", null))))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(String nome, String descricao, String token) throws Exception {
        String response = mockMvc.perform(post("/api/tipos-despesa")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(tipo(nome, descricao))))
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

    private Map<String, Object> tipo(String nome, String descricao) {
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
