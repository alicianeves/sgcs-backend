package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.TurmaRepository;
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

import static org.hamcrest.Matchers.nullValue;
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
class TurmaHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired TurmaRepository turmaRepository;

    private String adminToken;
    private long instrutorId;

    @BeforeEach
    void preparar() throws Exception {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin-turmas@sgcs.test", "admin-turmas", "senhaAdmin123"));
        adminToken = autenticar("admin-turmas", "senhaAdmin123");
        instrutorId = cadastrarPessoa("Professora Ana", "11144477735", "prof-ana",
                "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);
    }

    @Test
    void deveExecutarCrudFiltrosOrdenacaoEAtualizarContagemDaOficina() throws Exception {
        long oficinaId = cadastrarOficina("Artesanato");
        long quarta = cadastrarTurma(oficinaId, "Turma B", "QUARTA_FEIRA", "14:00", "15:30", instrutorId);
        long segunda = cadastrarTurma(oficinaId, "  Turma A  ", "SEGUNDA_FEIRA", "09:00", "10:30", instrutorId);

        mockMvc.perform(get("/api/oficinas/{id}/turmas?busca=turma&status=true", oficinaId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(segunda))
                .andExpect(jsonPath("$[0].identificacao").value("Turma A"))
                .andExpect(jsonPath("$[0].instrutorNome").value("Professora Ana"))
                .andExpect(jsonPath("$[0].quantidadeParticipantes").value(nullValue()))
                .andExpect(jsonPath("$[1].id").value(quarta));

        mockMvc.perform(get("/api/oficinas/{id}", oficinaId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeTurmas").value(2))
                .andExpect(jsonPath("$.turmas.length()").value(2));

        mockMvc.perform(put("/api/oficinas/{oficinaId}/turmas/{turmaId}", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(turma("Turma A manhã", "TERCA_FEIRA", "08:00", "09:00", instrutorId))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(segunda))
                .andExpect(jsonPath("$.diaSemana").value("TERCA_FEIRA"));

        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/inativar", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/inativar", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/oficinas/{id}/turmas?status=false", oficinaId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].dataInativacao").isNotEmpty());
        mockMvc.perform(get("/api/oficinas/{id}", oficinaId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeTurmas").value(2));
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/reativar", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/reativar", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/oficinas/{oficinaId}/turmas/{turmaId}", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(true))
                .andExpect(jsonPath("$.dataInativacao").doesNotExist());
        mockMvc.perform(delete("/api/oficinas/{oficinaId}/turmas/{turmaId}", oficinaId, segunda)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isMethodNotAllowed());
        assertTrue(turmaRepository.existsById(segunda));
    }

    @Test
    void deveValidarUnicidadeHorariosInstrutorEIntegridade() throws Exception {
        long oficina = cadastrarOficina("Dança");
        long outraOficina = cadastrarOficina("Yoga");
        cadastrarTurma(oficina, "Turma A", "SEGUNDA_FEIRA", "09:00", "10:00", instrutorId);

        postTurma(oficina, turma(" turma a ", "TERCA_FEIRA", "09:00", "10:00", instrutorId))
                .andExpect(status().isConflict());
        cadastrarTurma(outraOficina, "Turma A", "TERCA_FEIRA", "09:00", "10:00", instrutorId);
        postTurma(oficina, turma("Conflitante", "SEGUNDA_FEIRA", "09:30", "10:30", instrutorId))
                .andExpect(status().isUnprocessableEntity());
        cadastrarTurma(oficina, "Adjacente", "SEGUNDA_FEIRA", "10:00", "11:00", instrutorId);
        long turmaEdicao = cadastrarTurma(oficina, "Turma editavel", "QUARTA_FEIRA", "08:00", "09:00", instrutorId);
        mockMvc.perform(put("/api/oficinas/{oficinaId}/turmas/{turmaId}", oficina, turmaEdicao)
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(turma("Turma editavel", "SEGUNDA_FEIRA", "09:30", "10:30", instrutorId))))
                .andExpect(status().isUnprocessableEntity());

        long turmaReativacao = cadastrarTurma(oficina, "Turma reativavel", "QUINTA_FEIRA", "08:00", "09:00", instrutorId);
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/inativar", oficina, turmaReativacao)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(put("/api/oficinas/{oficinaId}/turmas/{turmaId}", oficina, turmaReativacao)
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(turma("Turma reativavel", "SEGUNDA_FEIRA", "09:30", "10:30", instrutorId))))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/reativar", oficina, turmaReativacao)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isUnprocessableEntity());
        postTurma(oficina, turma("Intervalo inválido", "SEXTA_FEIRA", "12:00", "12:00", instrutorId))
                .andExpect(status().isUnprocessableEntity());
        postTurma(oficina, turma(" ", "SEXTA_FEIRA", "12:00", "13:00", instrutorId))
                .andExpect(status().isBadRequest());

        long colaborador = cadastrarPessoa("Colaborador", "39053344705", "colab-turma",
                "senhaColab123", Perfil.COLABORADOR);
        postTurma(oficina, turma("Instrutor inválido", "SEXTA_FEIRA", "12:00", "13:00", colaborador))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(patch("/api/oficinas/{id}/inativar", oficina)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(delete("/api/pessoas/{id}", instrutorId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(delete("/api/pessoas/fisicas/{id}/acesso", instrutorId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void deveRespeitarOficinaInativaEscopoEPermissoes() throws Exception {
        long oficina = cadastrarOficina("Informática");
        long outra = cadastrarOficina("Música");
        long turmaId = cadastrarTurma(oficina, "Turma única", "SEXTA_FEIRA", "14:00", "15:00", instrutorId);
        mockMvc.perform(get("/api/oficinas/{oficinaId}/turmas/{turmaId}", outra, turmaId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/inativar", oficina, turmaId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/oficinas/{id}/inativar", oficina)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        postTurma(oficina, turma("Nova", "SEGUNDA_FEIRA", "08:00", "09:00", instrutorId))
                .andExpect(status().isUnprocessableEntity());
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/reativar", oficina, turmaId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isUnprocessableEntity());

        String professorToken = autenticar("prof-ana", "senhaProf123");
        mockMvc.perform(get("/api/oficinas").header("Authorization", bearer(professorToken)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/oficinas/{id}/turmas", oficina)
                        .header("Authorization", bearer(professorToken))).andExpect(status().isOk());
        mockMvc.perform(get("/api/projeto-reviver/instrutores").header("Authorization", bearer(professorToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(instrutorId));
        postTurma(outra, turma("Professor não cadastra", "SEGUNDA_FEIRA", "08:00", "09:00", instrutorId), professorToken)
                .andExpect(status().isForbidden());

        cadastrarPessoa("Gestora", "39053344705", "gestora-turma",
                "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarPessoa("Colaborador", "93541134780", "colaborador-turma",
                "senhaColab123", Perfil.COLABORADOR);
        String gestoraToken = autenticar("gestora-turma", "senhaGestora123");
        String colaboradorToken = autenticar("colaborador-turma", "senhaColab123");
        postTurma(outra, turma("Turma da gestão", "TERCA_FEIRA", "08:00", "09:00", instrutorId), gestoraToken)
                .andExpect(status().isCreated());
        postTurma(outra, turma("Turma do colaborador", "QUARTA_FEIRA", "08:00", "09:00", instrutorId), colaboradorToken)
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/oficinas")).andExpect(status().isUnauthorized());
    }

    @Test
    void deveConsultarTodasAsTurmasComFiltrosOrdenacaoEPermissoes() throws Exception {
        long yoga = cadastrarOficina("Yoga");
        long artesanato = cadastrarOficina("Artesanato");
        long turmaYoga = cadastrarTurma(yoga, "Turma Yoga", "QUARTA_FEIRA", "14:00", "15:00", instrutorId);
        long turmaArtesanato = cadastrarTurma(artesanato, "Turma Artesanato", "TERCA_FEIRA", "09:00", "10:00", instrutorId);
        long turmaInativa = cadastrarTurma(artesanato, "Turma Inativa", "SEXTA_FEIRA", "16:00", "17:00", instrutorId);
        mockMvc.perform(patch("/api/oficinas/{oficinaId}/turmas/{turmaId}/inativar", artesanato, turmaInativa)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/turmas?busca=turma&status=true")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(turmaArtesanato))
                .andExpect(jsonPath("$[0].oficinaNome").value("Artesanato"))
                .andExpect(jsonPath("$[0].quantidadeParticipantes").value(nullValue()))
                .andExpect(jsonPath("$[1].id").value(turmaYoga));

        mockMvc.perform(get("/api/turmas?oficinaId={oficinaId}&status=false", artesanato)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(turmaInativa));

        mockMvc.perform(get("/api/turmas/{id}", turmaYoga)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oficinaId").value(yoga));
        mockMvc.perform(get("/api/turmas/{id}", Long.MAX_VALUE)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/turmas")).andExpect(status().isUnauthorized());

        String professorToken = autenticar("prof-ana", "senhaProf123");
        mockMvc.perform(get("/api/turmas").header("Authorization", bearer(professorToken)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/turmas").header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/turmas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isMethodNotAllowed());
    }

    private long cadastrarOficina(String nome) throws Exception {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("nome", nome); dados.put("descricao", null); dados.put("participacaoObrigatoria", false);
        String resposta = mockMvc.perform(post("/api/oficinas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private long cadastrarTurma(long oficinaId, String identificacao, String dia,
                                String inicio, String fim, long professorId) throws Exception {
        String resposta = postTurma(oficinaId, turma(identificacao, dia, inicio, fim, professorId))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions postTurma(long oficinaId, Map<String, Object> dados) throws Exception {
        return postTurma(oficinaId, dados, adminToken);
    }

    private org.springframework.test.web.servlet.ResultActions postTurma(long oficinaId, Map<String, Object> dados,
                                                                          String token) throws Exception {
        return mockMvc.perform(post("/api/oficinas/{id}/turmas", oficinaId).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json(dados)));
    }

    private Map<String, Object> turma(String identificacao, String dia, String inicio, String fim, long professorId) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("identificacao", identificacao); dados.put("diaSemana", dia);
        dados.put("horarioInicio", inicio); dados.put("horarioFim", fim); dados.put("instrutorId", professorId);
        return dados;
    }

    private long cadastrarPessoa(String nome, String cpf, String usuario, String senha, Perfil perfil) throws Exception {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("telefone", "11999999999"); dados.put("cep", "01001000"); dados.put("logradouro", "Rua A");
        dados.put("numero", "1"); dados.put("bairro", "Centro"); dados.put("cidade", "São Paulo");
        dados.put("estado", "SP"); dados.put("nome", nome); dados.put("cpf", cpf);
        dados.put("dataNascimento", "1980-01-01"); dados.put("tipoCadastro", "PESSOA");
        dados.put("usuario", usuario); dados.put("senha", senha); dados.put("perfil", perfil);
        String resposta = mockMvc.perform(post("/api/pessoas/fisicas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object valor) { return objectMapper.writeValueAsString(valor); }
    private String bearer(String token) { return "Bearer " + token; }
}
