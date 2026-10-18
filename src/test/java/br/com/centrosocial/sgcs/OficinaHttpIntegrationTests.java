package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Models.ProjetoReviver.Oficina;
import br.com.centrosocial.sgcs.Repository.OficinaRepository;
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
class OficinaHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired OficinaRepository oficinaRepository;

    private String adminToken;

    @BeforeEach
    void criarAdministrador() {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin-oficinas@sgcs.test", "admin-oficinas", "senhaAdmin123"));
        adminToken = autenticar("admin-oficinas", "senhaAdmin123");
    }

    @Test
    void deveExecutarCadastroConsultaEdicaoEStatusLogico() throws Exception {
        long id = cadastrar("  Artesanato  ", "  Produção de peças  ", false, adminToken);

        mockMvc.perform(get("/api/oficinas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Artesanato"))
                .andExpect(jsonPath("$.descricao").value("Produção de peças"))
                .andExpect(jsonPath("$.participacaoObrigatoria").value(false))
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.quantidadeTurmas").value(0))
                .andExpect(jsonPath("$.turmas").isEmpty())
                .andExpect(jsonPath("$.dataCriacao").isNotEmpty());

        mockMvc.perform(put("/api/oficinas/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina("Artesanato criativo", " ", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.nome").value("Artesanato criativo"))
                .andExpect(jsonPath("$.descricao").doesNotExist())
                .andExpect(jsonPath("$.participacaoObrigatoria").value(true));

        mockMvc.perform(patch("/api/oficinas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Oficina inativa = oficinaRepository.findById(id).orElseThrow();
        LocalDateTime dataInativacao = inativa.getDataInativacao();
        assertFalse(inativa.isStatus());
        assertNotNull(dataInativacao);

        mockMvc.perform(patch("/api/oficinas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(dataInativacao, oficinaRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(delete("/api/oficinas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(oficinaRepository.existsById(id));

        mockMvc.perform(patch("/api/oficinas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/oficinas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Oficina reativada = oficinaRepository.findById(id).orElseThrow();
        assertTrue(reativada.isStatus());
        assertNull(reativada.getDataInativacao());
    }

    @Test
    void deveBuscarFiltrarEOrdenarOficinas() throws Exception {
        long yogaId = cadastrar("Yoga", null, false, adminToken);
        long artesanatoId = cadastrar("Artesanato", null, true, adminToken);
        long dancaId = cadastrar("Dança", null, true, adminToken);
        mockMvc.perform(patch("/api/oficinas/{id}/inativar", dancaId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/oficinas").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(artesanatoId))
                .andExpect(jsonPath("$[1].id").value(dancaId))
                .andExpect(jsonPath("$[2].id").value(yogaId));
        mockMvc.perform(get("/api/oficinas?busca=TESAN&status=true&participacaoObrigatoria=true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(artesanatoId))
                .andExpect(jsonPath("$[1]").doesNotExist());
        mockMvc.perform(get("/api/oficinas?status=false&participacaoObrigatoria=true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(dancaId));
    }

    @Test
    void deveValidarCamposUnicidadeERecursosInexistentes() throws Exception {
        long existente = cadastrar("Informática", null, false, adminToken);
        mockMvc.perform(patch("/api/oficinas/{id}/inativar", existente).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina(" informática ", null, true))))
                .andExpect(status().isConflict());

        long yoga = cadastrar("Yoga", null, false, adminToken);
        mockMvc.perform(put("/api/oficinas/{id}", yoga)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina("INFORMÁTICA", null, true))))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina(" ", null, false))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina("Oficina válida", "x".repeat(501), false))))
                .andExpect(status().isBadRequest());
        Map<String, Object> semObrigatoriedade = oficina("Sem definição", null, false);
        semObrigatoriedade.remove("participacaoObrigatoria");
        mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(semObrigatoriedade)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/oficinas/999999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/oficinas")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/oficinas").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());

        cadastrarUsuario("Gestora", "11144477735", "gestora-oficinas", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colab-oficinas", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "prof-oficinas", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        String gestorToken = autenticar("gestora-oficinas", "senhaGestora123");
        String colaboradorToken = autenticar("colab-oficinas", "senhaColab123");
        String professorToken = autenticar("prof-oficinas", "senhaProf123");
        cadastrar("Oficina da gestão", null, false, gestorToken);
        cadastrar("Oficina do colaborador", null, false, colaboradorToken);

        mockMvc.perform(get("/api/oficinas").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina("Oficina do professor", null, false))))
                .andExpect(status().isForbidden());
    }

    private long cadastrar(String nome, String descricao, boolean obrigatoria, String token) throws Exception {
        String response = mockMvc.perform(post("/api/oficinas")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(oficina(nome, descricao, obrigatoria))))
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

    private Map<String, Object> oficina(String nome, String descricao, boolean obrigatoria) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome);
        dados.put("descricao", descricao);
        dados.put("participacaoObrigatoria", obrigatoria);
        return dados;
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object value) { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }
}
