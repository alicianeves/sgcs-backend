package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.EventoRepository;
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
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EventoHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired EventoRepository eventoRepository;

    private String adminToken;

    @BeforeEach
    void prepararAdministrador() {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin@sgcs.test", "admin", "senhaAdmin123"));
        adminToken = autenticar("admin", "senhaAdmin123");
    }

    @Test
    void deveRespeitarPrivacidadeEPropriedadeSemExcecaoParaAdministrador() throws Exception {
        String colaboradorToken = criarUsuario("Colaboradora", "11144477735", "colab", "senhaColab123", Perfil.COLABORADOR);
        long publicoId = cadastrar("Reunião pública", "PUBLICO", false, "09:30", colaboradorToken);
        long privadoId = cadastrar("Compromisso particular", "PRIVADO", true, null, colaboradorToken);

        mockMvc.perform(get("/api/eventos").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(publicoId))
                .andExpect(jsonPath("$[0].podeGerenciar").value(false))
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/eventos/{id}", privadoId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/eventos/{id}", publicoId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(evento("Alterado", "PUBLICO", true, null))))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/eventos/{id}/inativar", publicoId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/eventos").header("Authorization", bearer(colaboradorToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].podeGerenciar").value(true));

        mockMvc.perform(put("/api/eventos/{id}", publicoId).header("Authorization", bearer(colaboradorToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(evento("Agora privado", "PRIVADO", true, null))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.visibilidade").value("PRIVADO"));
        mockMvc.perform(get("/api/eventos").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(put("/api/eventos/{id}", publicoId).header("Authorization", bearer(colaboradorToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(evento("Público novamente", "PUBLICO", true, null))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/eventos").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(publicoId));
    }

    @Test
    void deveExecutarCrudLogicoValidacoesFiltrosEOrdenacao() throws Exception {
        long futuro = cadastrar("Zeladoria", "PUBLICO", false, "10:00", adminToken);
        long diaTodo = cadastrar("Atividade comunitária", "PRIVADO", true, null, adminToken);

        mockMvc.perform(get("/api/eventos?busca=ATIVIDADE&tipo=ATIVIDADE&status=true&visibilidade=PRIVADO")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(diaTodo));
        mockMvc.perform(get("/api/eventos?dataInicio=2026-11-01&dataFim=2026-11-30")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/eventos?dataInicio=2026-12-01&dataFim=2026-11-01")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isUnprocessableContent());

        Map<String, Object> atravessaMes = evento("Virada do mês", "PUBLICO", false, "23:00");
        atravessaMes.put("dataInicio", "2026-10-31");
        atravessaMes.put("dataFim", "2026-11-01");
        atravessaMes.put("horarioFim", "01:00");
        mockMvc.perform(post("/api/eventos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(atravessaMes)))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/eventos?dataInicio=2026-11-01&dataFim=2026-11-01")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Virada do mês"));

        Map<String, Object> semHorario = evento("Sem horário", "PUBLICO", false, null);
        mockMvc.perform(post("/api/eventos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(semHorario)))
                .andExpect(status().isUnprocessableContent());

        Map<String, Object> fimInvalido = evento("Fim inválido", "PUBLICO", false, "10:00");
        fimInvalido.put("horarioFim", "10:00");
        mockMvc.perform(post("/api/eventos").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(fimInvalido)))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(patch("/api/eventos/{id}/inativar", futuro).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/eventos/{id}/inativar", futuro).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/eventos?status=false").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].dataInativacao").isNotEmpty());
        mockMvc.perform(patch("/api/eventos/{id}/reativar", futuro).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/eventos/{id}", futuro).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(eventoRepository.existsById(futuro));
    }

    @Test
    void devePermitirTodosOsPerfisEExigirAutenticacao() throws Exception {
        mockMvc.perform(get("/api/eventos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/eventos").header("Authorization", bearer(adminToken))).andExpect(status().isOk());

        for (Object[] usuario : new Object[][]{
                {"Gestora", "39053344705", "gestora", Perfil.ATENDIMENTO_GESTAO},
                {"Colaborador", "93541134780", "colaborador", Perfil.COLABORADOR},
                {"Professora", "86288366757", "professora", Perfil.PROFESSOR_INSTRUTOR}
        }) {
            String token = criarUsuario((String) usuario[0], (String) usuario[1], (String) usuario[2], "senhaTeste123", (Perfil) usuario[3]);
            mockMvc.perform(post("/api/eventos").header("Authorization", bearer(token))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(evento("Evento de " + usuario[0], "PRIVADO", true, null))))
                    .andExpect(status().isCreated());
        }
        assertEquals(3, eventoRepository.count());
    }

    private long cadastrar(String titulo, String visibilidade, boolean diaInteiro, String horario, String token) throws Exception {
        String resposta = mockMvc.perform(post("/api/eventos").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(evento(titulo, visibilidade, diaInteiro, horario))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private Map<String, Object> evento(String titulo, String visibilidade, boolean diaInteiro, String horario) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("titulo", titulo);
        dados.put("tipo", titulo.contains("Atividade") ? "ATIVIDADE" : "REUNIAO");
        dados.put("publicoAlvo", "Comunidade");
        dados.put("dataInicio", "2026-11-10");
        dados.put("horarioInicio", horario);
        dados.put("dataFim", "2026-11-10");
        dados.put("horarioFim", horario == null ? null : "11:00");
        dados.put("diaInteiro", diaInteiro);
        dados.put("local", "Centro Social");
        dados.put("descricao", "Descrição do compromisso");
        dados.put("visibilidade", visibilidade);
        return dados;
    }

    private String criarUsuario(String nome, String cpf, String usuario, String senha, Perfil perfil) throws Exception {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("telefone", "11999999999"); dados.put("cep", "01001000");
        dados.put("logradouro", "Rua A"); dados.put("numero", "1"); dados.put("bairro", "Centro");
        dados.put("cidade", "São Paulo"); dados.put("estado", "SP"); dados.put("nome", nome);
        dados.put("cpf", cpf); dados.put("dataNascimento", "1990-01-01"); dados.put("tipoCadastro", "PESSOA");
        dados.put("usuario", usuario); dados.put("senha", senha); dados.put("perfil", perfil);
        mockMvc.perform(post("/api/pessoas/fisicas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated());
        return autenticar(usuario, senha);
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String bearer(String token) { return "Bearer " + token; }
    private String json(Object value) { return objectMapper.writeValueAsString(value); }
}
