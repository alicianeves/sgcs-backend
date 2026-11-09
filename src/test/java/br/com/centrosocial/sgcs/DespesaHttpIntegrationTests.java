package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Models.Financeiro.Despesa;
import br.com.centrosocial.sgcs.Models.Financeiro.TipoDespesa;
import br.com.centrosocial.sgcs.Models.Pessoa.Perfil;
import br.com.centrosocial.sgcs.Repository.DespesaRepository;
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
class DespesaHttpIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired AuthService authService;
    @Autowired TipoDespesaRepository tipoDespesaRepository;
    @Autowired DespesaRepository despesaRepository;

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
        TipoDespesa tipo = tipo("Energia", true);
        long id = cadastrar(despesa("  Conta   de energia  ", tipo.getId(), "350.75", "2025-01-10",
                "  Referente   à sede  "), adminToken);

        mockMvc.perform(get("/api/despesas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.descricao").value("Conta de energia"))
                .andExpect(jsonPath("$.tipoDespesa.id").value(tipo.getId()))
                .andExpect(jsonPath("$.tipoDespesa.nome").value("Energia"))
                .andExpect(jsonPath("$.valor").value(350.75))
                .andExpect(jsonPath("$.dataVencimento").value("2025-01-10"))
                .andExpect(jsonPath("$.observacoes").value("Referente à sede"))
                .andExpect(jsonPath("$.status").value(true));

        mockMvc.perform(put("/api/despesas/{id}", id).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Energia sede", tipo.getId(), "400.00", "2026-12-10", " "))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.descricao").value("Energia sede"))
                .andExpect(jsonPath("$.observacoes").doesNotExist());

        mockMvc.perform(patch("/api/despesas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Despesa inativa = despesaRepository.findById(id).orElseThrow();
        LocalDateTime dataInativacao = inativa.getDataInativacao();
        assertFalse(inativa.isStatus());
        assertNotNull(dataInativacao);

        mockMvc.perform(patch("/api/despesas/{id}/inativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        assertEquals(dataInativacao, despesaRepository.findById(id).orElseThrow().getDataInativacao());

        mockMvc.perform(delete("/api/despesas/{id}", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isMethodNotAllowed());
        assertTrue(despesaRepository.existsById(id));

        mockMvc.perform(patch("/api/despesas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mockMvc.perform(patch("/api/despesas/{id}/reativar", id).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        Despesa reativada = despesaRepository.findById(id).orElseThrow();
        assertTrue(reativada.isStatus());
        assertNull(reativada.getDataInativacao());
    }

    @Test
    void devePermitirDescricoesRepetidasEBuscarComFiltrosInclusivos() throws Exception {
        TipoDespesa energia = tipo("Energia", true);
        TipoDespesa agua = tipo("Água", true);
        long primeira = cadastrar(despesa("Conta mensal", energia.getId(), "100", "2026-10-01", null), adminToken);
        long segunda = cadastrar(despesa("Conta mensal", energia.getId(), "120", "2026-11-01", null), adminToken);
        long terceira = cadastrar(despesa("Abastecimento", agua.getId(), "80", "2026-10-15", null), adminToken);
        mockMvc.perform(patch("/api/despesas/{id}/inativar", terceira).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/despesas?busca=MENSAL&tipoDespesaId={tipo}&dataVencimentoInicio=2026-10-01&dataVencimentoFim=2026-11-01&status=true",
                        energia.getId()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(primeira))
                .andExpect(jsonPath("$[1].id").value(segunda));

        mockMvc.perform(get("/api/despesas?status=false").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(terceira));
        mockMvc.perform(get("/api/despesas?dataVencimentoInicio=2026-12-01&dataVencimentoFim=2026-11-01")
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void deveValidarCamposETiposAtivosPreservandoHistorico() throws Exception {
        TipoDespesa tipoHistorico = tipo("Manutenção", true);
        long id = cadastrar(despesa("Reparo", tipoHistorico.getId(), "90", "2024-01-01", null), adminToken);
        tipoHistorico.setStatus(false);
        tipoHistorico.setDataInativacao(LocalDateTime.now());
        tipoDespesaRepository.save(tipoHistorico);

        mockMvc.perform(put("/api/despesas/{id}", id).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Reparo histórico", tipoHistorico.getId(), "95", "2024-01-01", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoDespesa.status").value(false));

        mockMvc.perform(post("/api/despesas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Nova", tipoHistorico.getId(), "10", "2026-01-01", null))))
                .andExpect(status().isUnprocessableContent());

        TipoDespesa outroInativo = tipo("Outro inativo", false);
        mockMvc.perform(put("/api/despesas/{id}", id).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Reparo", outroInativo.getId(), "95", "2024-01-01", null))))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/despesas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa(" ", null, "0", null, "x".repeat(1001)))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/despesas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Precisão", tipoHistorico.getId(), "1.999", "2026-01-01", null))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/despesas").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Tipo inexistente", 999999L, "10", "2026-01-01", null))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/despesas/999999").header("Authorization", bearer(adminToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deveAplicarAutorizacaoAosPerfis() throws Exception {
        mockMvc.perform(get("/api/despesas")).andExpect(status().isUnauthorized());
        TipoDespesa tipo = tipo("Administrativa", true);

        cadastrarUsuario("Gestora", "11144477735", "gestora-despesa", "senhaGestora123", Perfil.ATENDIMENTO_GESTAO);
        cadastrarUsuario("Colaborador", "39053344705", "colaborador-despesa", "senhaColab123", Perfil.COLABORADOR);
        cadastrarUsuario("Professor", "93541134780", "professor-despesa", "senhaProf123", Perfil.PROFESSOR_INSTRUTOR);

        cadastrar(despesa("Gestão", tipo.getId(), "10", "2026-01-01", null),
                autenticar("gestora-despesa", "senhaGestora123"));
        cadastrar(despesa("Colaboração", tipo.getId(), "20", "2026-01-02", null),
                autenticar("colaborador-despesa", "senhaColab123"));
        String professorToken = autenticar("professor-despesa", "senhaProf123");

        mockMvc.perform(get("/api/despesas").header("Authorization", bearer(professorToken)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/despesas").header("Authorization", bearer(professorToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(despesa("Professor", tipo.getId(), "10", "2026-01-01", null))))
                .andExpect(status().isForbidden());
    }

    private TipoDespesa tipo(String nome, boolean ativo) {
        TipoDespesa tipo = new TipoDespesa();
        tipo.setNome(nome);
        tipo.setStatus(ativo);
        tipo.setDataCriacao(LocalDateTime.now());
        tipo.setDataInativacao(ativo ? null : LocalDateTime.now());
        return tipoDespesaRepository.save(tipo);
    }

    private long cadastrar(Map<String, Object> dados, String token) throws Exception {
        String response = mockMvc.perform(post("/api/despesas").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json(dados)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private Map<String, Object> despesa(String descricao, Long tipoDespesaId, String valor,
                                        String dataVencimento, String observacoes) {
        Map<String, Object> dados = new LinkedHashMap<>();
        dados.put("descricao", descricao);
        dados.put("tipoDespesaId", tipoDespesaId);
        dados.put("valor", valor == null ? null : new BigDecimal(valor));
        dados.put("dataVencimento", dataVencimento);
        dados.put("observacoes", observacoes);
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
