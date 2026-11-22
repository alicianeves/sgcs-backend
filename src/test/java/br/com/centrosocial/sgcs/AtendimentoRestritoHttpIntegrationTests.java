package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Pessoa.Fisica;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Models.Pessoa.TipoCadastro;
import br.com.centrosocial.sgcs.Repository.AtendimentoRestritoRepository;
import br.com.centrosocial.sgcs.Repository.AtendimentoRestritoVersaoRepository;
import br.com.centrosocial.sgcs.Repository.FisicaRepository;
import br.com.centrosocial.sgcs.Service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Import(AtendimentoRestritoHttpIntegrationTests.FixedClockConfig.class)
class AtendimentoRestritoHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired FisicaRepository fisicaRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired AtendimentoRestritoRepository atendimentoRepository;
    @Autowired AtendimentoRestritoVersaoRepository versaoRepository;

    private String adminToken;
    private Fisica pessoaAtendida;

    @BeforeEach
    void prepararDados() {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin@sgcs.test", "admin", "senhaAdmin123"));
        adminToken = autenticar("admin", "senhaAdmin123");
        pessoaAtendida = pessoa("Pessoa Atendida", "11144477735", true, null, null, null);
    }

    @Test
    void deveCadastrarComIdempotenciaCriptografiaEListaSemConteudo() throws Exception {
        long tipoId = cadastrarTipo("Atendimento social");
        String key = UUID.randomUUID().toString();
        Map<String, Object> request = atendimento(pessoaAtendida.getId(), tipoId,
                "2026-11-21", "14:30", "Relato extremamente confidencial", "Observação reservada");

        String response = mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken))
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.pessoa.nome").value("Pessoa Atendida"))
                .andExpect(jsonPath("$.pessoa.cpfMascarado").value("***.444.777-**"))
                .andExpect(jsonPath("$.relato").value("Relato extremamente confidencial"))
                .andExpect(jsonPath("$.versao").value(0))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(response).get("id").asLong();

        var stored = atendimentoRepository.findById(id).orElseThrow();
        assertNotEquals("Relato extremamente confidencial", stored.getRelatoCriptografado());
        assertFalse(stored.getRelatoCriptografado().contains("confidencial"));
        assertEquals(1, versaoRepository.buscarVersoes(id).size());
        assertFalse(versaoRepository.buscarVersoes(id).get(0).getRelatoCriptografado().contains("confidencial"));

        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        assertEquals(1, atendimentoRepository.count());

        request.put("relato", "Conteúdo diferente");
        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/atendimentos-restritos?busca=ATENDIDA&page=0&size=12")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.conteudo[0].id").value(id))
                .andExpect(jsonPath("$.conteudo[0].relato").doesNotExist())
                .andExpect(jsonPath("$.conteudo[0].observacoes").doesNotExist());
    }

    @Test
    void deveEditarComVersaoMotivoEHistoricoCriptografado() throws Exception {
        long tipoId = cadastrarTipo("Acolhimento");
        long id = cadastrarAtendimento(atendimento(pessoaAtendida.getId(), tipoId,
                "2026-11-20", "09:15", "Primeiro relato", null), UUID.randomUUID().toString(), adminToken);

        Map<String, Object> update = new LinkedHashMap<>();
        update.put("tipoId", tipoId);
        update.put("data", "2026-11-20");
        update.put("horario", "10:00");
        update.put("relato", "Relato atualizado");
        update.put("observacoes", "  observação atual  ");
        update.put("versao", 0);
        update.put("motivoAlteracao", "  Correção solicitada pela gestão  ");

        mockMvc.perform(put("/api/atendimentos-restritos/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pessoa.id").value(pessoaAtendida.getId()))
                .andExpect(jsonPath("$.relato").value("Relato atualizado"))
                .andExpect(jsonPath("$.observacoes").value("observação atual"))
                .andExpect(jsonPath("$.versao").value(1));

        mockMvc.perform(get("/api/atendimentos-restritos/{id}/versoes", id)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].numeroVersao").value(1))
                .andExpect(jsonPath("$[0].motivoAlteracao").value("Correção solicitada pela gestão"))
                .andExpect(jsonPath("$[0].relato").value("Relato atualizado"))
                .andExpect(jsonPath("$[1].numeroVersao").value(0))
                .andExpect(jsonPath("$[1].relato").value("Primeiro relato"));

        update.put("relato", "Não deve sobrescrever");
        mockMvc.perform(put("/api/atendimentos-restritos/{id}", id)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content(json(update)))
                .andExpect(status().isConflict());
        assertEquals(2, versaoRepository.buscarVersoes(id).size());
    }

    @Test
    void deveValidarPessoaTipoDataCamposEPeriodo() throws Exception {
        long tipoId = cadastrarTipo("Psicossocial");
        Fisica inativa = pessoa("Pessoa Inativa", "39053344705", false, null, null, null);

        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(atendimento(inativa.getId(), tipoId, "2026-11-21", "10:00", "Relato", null))))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(atendimento(999999L, tipoId, "2026-11-21", "10:00", "Relato", null))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(atendimento(pessoaAtendida.getId(), tipoId, "2026-11-23", "10:00", "Relato", null))))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(atendimento(pessoaAtendida.getId(), tipoId, "2026-11-21", "10:00", " ", null))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/atendimentos-restritos?dataInicio=2026-11-22&dataFim=2026-11-01")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isUnprocessableContent());
        mockMvc.perform(get("/api/atendimentos-restritos?size=101")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/tipos-atendimento-restrito/{id}/inativar", tipoId)
                        .header("Authorization", bearer(adminToken))).andExpect(status().isNoContent());
        mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(atendimento(pessoaAtendida.getId(), tipoId, "2026-11-21", "10:00", "Relato", null))))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void deveAplicarPermissoesDoModuloEDoCatalogo() throws Exception {
        String gestao = tokenUsuario("Gestora", "93541134780", "gestora-restrito",
                "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        String colaborador = tokenUsuario("Colaborador", "86288366757", "colab-restrito",
                "senhaColab123", Perfil.COLABORADOR);
        String professor = tokenUsuario("Professor", "15350946056", "prof-restrito",
                "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        mockMvc.perform(get("/api/atendimentos-restritos")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/atendimentos-restritos").header("Authorization", bearer(gestao)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/tipos-atendimento-restrito").header("Authorization", bearer(gestao)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/tipos-atendimento-restrito").header("Authorization", bearer(gestao))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"Tipo\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/atendimentos-restritos").header("Authorization", bearer(colaborador)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/atendimentos-restritos").header("Authorization", bearer(professor)))
                .andExpect(status().isForbidden());
    }

    private long cadastrarTipo(String nome) throws Exception {
        String response = mockMvc.perform(post("/api/tipos-atendimento-restrito")
                        .header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nome", nome, "descricao", "Descrição"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long cadastrarAtendimento(Map<String, Object> request, String key, String token) throws Exception {
        String response = mockMvc.perform(post("/api/atendimentos-restritos")
                        .header("Authorization", bearer(token)).header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Map<String, Object> atendimento(Long pessoaId, Long tipoId, String data, String horario,
                                            String relato, String observacoes) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("pessoaId", pessoaId);
        request.put("tipoId", tipoId);
        request.put("data", data);
        request.put("horario", horario);
        request.put("relato", relato);
        request.put("observacoes", observacoes);
        return request;
    }

    private Fisica pessoa(String nome, String cpf, boolean status, String usuario, String senha, Perfil perfil) {
        Fisica pessoa = new Fisica();
        pessoa.setNome(nome);
        pessoa.setCpf(cpf);
        pessoa.setDataNascimento(LocalDate.of(1985, 1, 1));
        pessoa.setTipoCadastro(TipoCadastro.PESSOA);
        pessoa.setStatus(status);
        pessoa.setDataCriacao(LocalDateTime.now());
        pessoa.setUsuario(usuario);
        pessoa.setSenha(senha == null ? null : passwordEncoder.encode(senha));
        pessoa.setPerfil(perfil);
        return fisicaRepository.save(pessoa);
    }

    private String tokenUsuario(String nome, String cpf, String usuario, String senha, Perfil perfil) {
        pessoa(nome, cpf, true, usuario, senha, perfil);
        return autenticar(usuario, senha);
    }

    private String autenticar(String usuario, String senha) {
        return authService.login(new LoginRequest(usuario, senha)).token();
    }

    private String json(Object value) throws Exception { return objectMapper.writeValueAsString(value); }
    private String bearer(String token) { return "Bearer " + token; }

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-11-22T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }
}
