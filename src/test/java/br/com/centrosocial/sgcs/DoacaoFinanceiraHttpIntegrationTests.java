package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.Models.Pessoa.*;
import br.com.centrosocial.sgcs.Repository.*;
import br.com.centrosocial.sgcs.Service.AuthService;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(DoacaoFinanceiraHttpIntegrationTests.RelogioTeste.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DoacaoFinanceiraHttpIntegrationTests {
    private static final String URL = "/api/doacoes-financeiras";
    private static final String MYSQL_URL = System.getenv("SGCS_DOACAO_TEST_MYSQL_URL");
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AuthService auth;
    @Autowired PasswordEncoder encoder;
    @Autowired FisicaRepository fisicas;
    @Autowired JuridicaRepository juridicas;
    @Autowired MovimentoRepository movimentos;
    @Autowired DoacaoFinanceiraRepository doacoes;
    @Autowired JdbcTemplate sql;
    private String admin, gestao, colaborador, professor;
    private Long fisicaId, juridicaId;

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry props) {
        if (MYSQL_URL == null) return;
        if (!MYSQL_URL.matches("jdbc:mysql://(?:127\\.0\\.0\\.1|localhost|sgcs-v17-mysql-api):3306/sgcs_v17_api_test(?:\\?.*)?")) {
            throw new IllegalArgumentException("Use apenas o MySQL isolado sgcs_v17_api_test.");
        }
        props.add("spring.datasource.url", () -> MYSQL_URL);
        props.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        props.add("spring.datasource.username", () -> System.getenv("SGCS_DOACAO_TEST_MYSQL_USER"));
        props.add("spring.datasource.password", () -> System.getenv("SGCS_DOACAO_TEST_MYSQL_PASSWORD"));
        props.add("spring.jpa.hibernate.ddl-auto", () -> "none");
    }

    @BeforeAll
    void preparar() {
        if (MYSQL_URL == null) sql.update("insert into caixa (id,nome) values (1,'Caixa institucional')");
        admin = usuario("admin-doacao", "52998224725", Perfil.ADMINISTRADOR);
        gestao = usuario("gestao-doacao", "93541134780", Perfil.ATENDIMENTO_GESTAO);
        colaborador = usuario("colab-doacao", "86288366757", Perfil.COLABORADOR);
        professor = usuario("prof-doacao", "15350946056", Perfil.PROFESSOR_INSTRUTOR);
        fisicaId = fisicas.findByUsuarioAndStatusTrue("gestao-doacao").orElseThrow().getId();
        Juridica juridica = new Juridica();
        juridica.setRazaoSocial("Instituição de Teste");
        juridica.setCnpj("11222333000181");
        juridica.setStatus(false);
        juridicaId = juridicas.save(juridica).getId();
    }

    @BeforeEach
    void limparLancamentosDeTeste() {
        sql.update("delete from movimento where natureza = 'ESTORNO_DOACAO'");
        sql.update("delete from movimento");
        sql.update("delete from doacao_financeira");
    }

    @Test
    void registraTresModalidadesEListaComFiltros() throws Exception {
        Map<String, Object> fisica = corpo("FISICA", "100.70");
        fisica.put("doadorId", fisicaId);
        fisica.put("observacoes", "  Doação de teste  ");
        cadastrar(admin, "fisica", fisica).andExpect(status().isCreated())
                .andExpect(jsonPath("$.doacao.doador.id").value(fisicaId))
                .andExpect(jsonPath("$.entrada.valor").value("100.70"))
                .andExpect(jsonPath("$.entrada.caixaId").value(1))
                .andExpect(jsonPath("$.entrada.dataMovimentacao").value("2026-11-21"))
                .andExpect(jsonPath("$.observacoes").value("Doação de teste"));

        Map<String, Object> juridica = corpo("JURIDICA", "12.34");
        juridica.put("doadorId", juridicaId);
        juridica.put("formaRecebimento", "OUTRA");
        juridica.put("descricaoForma", "  Cheque  ");
        juridica.put("dataRecebimento", "2026-11-22");
        cadastrar(gestao, "juridica", juridica).andExpect(status().isCreated())
                .andExpect(jsonPath("$.doacao.doador.ativo").value(false))
                .andExpect(jsonPath("$.doacao.descricaoForma").value("Cheque"));

        var anonima = corpo("ANONIMA", "1");
        anonima.put("formaRecebimento", "DINHEIRO");
        cadastrar(admin, "anonima", anonima).andExpect(status().isCreated()).andExpect(jsonPath("$.doacao.doador").isEmpty());
        assertEquals(3, movimentos.count());

        mvc.perform(get(URL).header("Authorization", auth(admin)).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(3))
                .andExpect(jsonPath("$.conteudo[0].tipoDoador").value("JURIDICA"));
        mvc.perform(get(URL).header("Authorization", auth(admin)).param("busca", "INSTITUIÇÃO")
                        .param("dataInicio", "2026-11-22").param("dataFim", "2026-11-22")
                        .param("tipoDoador", "JURIDICA").param("formaRecebimento", "OUTRA").param("situacao", "CONFIRMADA"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElementos").value(1));
        mvc.perform(get(URL + "/doadores").header("Authorization", auth(gestao)).param("tipo", "JURIDICA").param("busca", "teste"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(juridicaId));
    }

    @Test
    void validaValorDataFormaEIdentificacao() throws Exception {
        for (String valor : List.of("0", "-1", "1.001", "10000000000.00", "abc")) {
            cadastrar(admin, "invalido", corpo("ANONIMA", valor)).andExpect(status().isBadRequest());
        }
        for (String data : List.of("2026-11-23", "2026-02-30")) {
            var dados = corpo("ANONIMA", "1");
            dados.put("dataRecebimento", data);
            cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        }
        cadastrar(admin, "invalido", corpo("FISICA", "1")).andExpect(status().isBadRequest());
        var dados = corpo("ANONIMA", "1");
        dados.put("doadorId", fisicaId);
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        dados.put("tipoDoador", "JURIDICA");
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        dados.put("doadorId", -1);
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        dados.put("doadorId", 999999L);
        cadastrar(admin, "invalido", dados).andExpect(status().isNotFound());
        dados = corpo("ANONIMA", "1");
        dados.put("formaRecebimento", "OUTRA");
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        dados.put("formaRecebimento", "BOLETO");
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        dados.remove("valor");
        cadastrar(admin, "invalido", dados).andExpect(status().isBadRequest());
        mvc.perform(get(URL).header("Authorization", auth(admin)).param("situacao", "X")).andExpect(status().isBadRequest());
        assertEquals(0, movimentos.count());
    }

    @Test
    void estornaSemApagarEConfirmaOValorCorrigido() throws Exception {
        long id = id(cadastrar(admin, "errada", corpo("ANONIMA", "1000.00")).andExpect(status().isCreated()));
        estornar(gestao, id, "").andExpect(status().isBadRequest());
        estornar(gestao, id, "Valor informado incorretamente").andExpect(status().isOk())
                .andExpect(jsonPath("$.doacao.situacao").value("ESTORNADA"))
                .andExpect(jsonPath("$.doacao.valor").value("1000.00"))
                .andExpect(jsonPath("$.estorno.valor").value("1000.00"))
                .andExpect(jsonPath("$.estorno.registradoPor.nome").value("gestao-doacao"))
                .andExpect(jsonPath("$.estorno.dataCriacao").value("2026-11-22T23:30:00"))
                .andExpect(jsonPath("$.estorno.movimentoOriginalId").isNumber());
        estornar(gestao, id, "Outra tentativa").andExpect(status().isConflict());
        estornar(gestao, 999999L, "Inexistente").andExpect(status().isNotFound());
        cadastrar(admin, "correta", corpo("ANONIMA", "100.00")).andExpect(status().isCreated());
        assertEquals(0, new BigDecimal("100.00").compareTo(movimentos.calcularSaldo(1L)));
        assertEquals(3, movimentos.count());
        mvc.perform(get(URL + "/" + id).header("Authorization", auth(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estorno.justificativa").value("Valor informado incorretamente"));
        mvc.perform(put(URL + "/" + id).header("Authorization", auth(admin))).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void serializaReenviosEEstornosConcorrentes() throws Exception {
        var dados = corpo("ANONIMA", "10.00");
        assertEquals(List.of(200, 201), simultaneos(() -> codigo(cadastrar(admin, "paralela", dados))));
        cadastrar(admin, "paralela", corpo("ANONIMA", "11.00")).andExpect(status().isConflict());
        cadastrar(admin, "outra-chave", dados).andExpect(status().isCreated());
        assertEquals(2, doacoes.count());
        assertEquals(2, movimentos.count());
        long id = id(cadastrar(admin, "paralela", dados).andExpect(status().isOk()));
        assertEquals(List.of(200, 409), simultaneos(() -> codigo(estornar(gestao, id, "Correção concorrente"))));
        assertEquals(3, movimentos.count());
    }

    @Test
    void reverteTransacaoSeFalharGravacaoDoMovimento() throws Exception {
        sql.execute("alter table movimento add constraint ck_teste_recusa check (valor <> 44.44 and natureza <> 'ESTORNO_DOACAO')");
        try {
            cadastrar(admin, "recusada", corpo("ANONIMA", "44.44")).andExpect(status().isConflict());
            assertEquals(0, doacoes.count());
            long id = id(cadastrar(admin, "confirmada", corpo("ANONIMA", "5.00")).andExpect(status().isCreated()));
            estornar(admin, id, "Correção").andExpect(status().isConflict());
            mvc.perform(get(URL + "/" + id).header("Authorization", auth(admin)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.doacao.situacao").value("CONFIRMADA"))
                    .andExpect(jsonPath("$.estorno").isEmpty());
            assertEquals(1, movimentos.count());
        } finally {
            sql.execute("alter table movimento " + (MYSQL_URL == null ? "drop constraint" : "drop check") + " ck_teste_recusa");
        }
    }

    @Test
    void consultaCaixaComSaldoGlobalEExtratoFiltrado() throws Exception {
        long id = id(cadastrar(admin, "entrada-extrato", corpo("ANONIMA", "1000.00")).andExpect(status().isCreated()));
        estornar(gestao, id, "Correção de lançamento").andExpect(status().isOk());
        cadastrar(admin, "nova-entrada", corpo("ANONIMA", "100.00")).andExpect(status().isCreated());

        String caixa = "/api/caixa";
        mvc.perform(get(caixa).header("Authorization", auth(gestao)).param("dataInicio", "2026-11-22")
                        .param("dataFim", "2026-11-22").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saldoRegistrado").value("100.00"))
                .andExpect(jsonPath("$.entradas").value("1100.00"))
                .andExpect(jsonPath("$.estornos").value("1000.00"))
                .andExpect(jsonPath("$.totalMovimentos").value(1))
                .andExpect(jsonPath("$.movimentos[0].natureza").value("ESTORNO"))
                .andExpect(jsonPath("$.movimentos[0].origem").value("DOACAO_FINANCEIRA"))
                .andExpect(jsonPath("$.movimentos[0].registroOrigemId").value(id))
                .andExpect(jsonPath("$.movimentos[0].movimentoOriginalId").isNumber());
        mvc.perform(get(caixa).header("Authorization", auth(admin)).param("size", "1").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPaginas").value(3))
                .andExpect(jsonPath("$.movimentos[0].natureza").value("ENTRADA"))
                .andExpect(jsonPath("$.movimentos[0].valor").value("100.00"));
        mvc.perform(get(caixa).header("Authorization", auth(admin)).param("dataInicio", "2026-11-23")
                        .param("dataFim", "2026-11-22")).andExpect(status().isBadRequest());
        mvc.perform(get(caixa).header("Authorization", auth(colaborador))).andExpect(status().isForbidden());
        mvc.perform(get(caixa).header("Authorization", auth(professor))).andExpect(status().isForbidden());
        mvc.perform(get(caixa)).andExpect(status().isUnauthorized());
    }

    @Test
    void protegeTodasAsRotasPorPerfil() throws Exception {
        long id = id(cadastrar(admin, "protegida", corpo("ANONIMA", "1")).andExpect(status().isCreated()));
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        for (String token : List.of(colaborador, professor)) {
            mvc.perform(get(URL).header("Authorization", auth(token))).andExpect(status().isForbidden());
            mvc.perform(get(URL + "/" + id).header("Authorization", auth(token))).andExpect(status().isForbidden());
            mvc.perform(get(URL + "/doadores").param("tipo", "FISICA").header("Authorization", auth(token))).andExpect(status().isForbidden());
            cadastrar(token, "proibida", corpo("ANONIMA", "1")).andExpect(status().isForbidden());
            estornar(token, id, "Sem permissão").andExpect(status().isForbidden());
        }
        mvc.perform(get(URL).header("Authorization", auth(gestao))).andExpect(status().isOk());
    }

    private String usuario(String nome, String cpf, Perfil perfil) {
        Fisica f = new Fisica();
        f.setNome(nome);
        f.setCpf(cpf);
        f.setDataNascimento(LocalDate.of(1985, 1, 1));
        f.setTipoCadastro(TipoCadastro.PESSOA);
        f.setStatus(true);
        f.setUsuario(nome);
        f.setSenha(encoder.encode("senha-teste-2026"));
        f.setPerfil(perfil);
        fisicas.save(f);
        return auth.login(new LoginRequest(nome, "senha-teste-2026")).token();
    }

    private ResultActions cadastrar(String token, String chave, Map<String, Object> dados) throws Exception {
        return mvc.perform(post(URL).header("Authorization", auth(token)).header("Idempotency-Key", chave)
                .contentType("application/json").content(json.writeValueAsString(dados)));
    }

    private ResultActions estornar(String token, long id, String motivo) throws Exception {
        return mvc.perform(post(URL + "/" + id + "/estorno").header("Authorization", auth(token))
                .contentType("application/json").content(json.writeValueAsString(Map.of("justificativa", motivo))));
    }

    private long id(ResultActions resposta) throws Exception {
        return json.readTree(resposta.andReturn().getResponse().getContentAsString()).path("doacao").path("id").asLong();
    }

    private static int codigo(ResultActions resposta) { return resposta.andReturn().getResponse().getStatus(); }
    private static String auth(String token) { return "Bearer " + token; }
    private static Map<String, Object> corpo(String tipo, String valor) {
        return new HashMap<>(Map.of("tipoDoador", tipo, "valor", valor, "dataRecebimento", "2026-11-21", "formaRecebimento", "PIX"));
    }

    private static List<Integer> simultaneos(Callable<Integer> chamada) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        Callable<Integer> concorrente = () -> { iniciar.await(); return chamada.call(); };
        try {
            Future<Integer> a = pool.submit(concorrente);
            Future<Integer> b = pool.submit(concorrente);
            iniciar.countDown();
            return java.util.stream.Stream.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS)).sorted().toList();
        } finally {
            pool.shutdownNow();
        }
    }

    @TestConfiguration
    static class RelogioTeste {
        @Bean
        @Primary
        Clock relogioFixo() {
            return Clock.fixed(Instant.parse("2026-11-23T02:30:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }
}
