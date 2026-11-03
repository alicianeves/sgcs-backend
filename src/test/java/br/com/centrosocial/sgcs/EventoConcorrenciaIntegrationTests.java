package br.com.centrosocial.sgcs;

import br.com.centrosocial.sgcs.DTO.Auth.LoginRequest;
import br.com.centrosocial.sgcs.DTO.Auth.SetupRequest;
import br.com.centrosocial.sgcs.Repository.EventoRepository;
import br.com.centrosocial.sgcs.Service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@Import(EventoConcorrenciaIntegrationTests.FixedClockConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class EventoConcorrenciaIntegrationTests {
    @Autowired MockMvc mockMvc;
    @Autowired AuthService authService;
    @Autowired EventoRepository eventoRepository;

    @Test
    void deveSerializarCadastrosConflitantesSimultaneos() throws Exception {
        authService.configurarAdministradorInicial(new SetupRequest(
                "11999999999", "01001000", "Rua Admin", "1", "Centro", "São Paulo", "SP",
                "Administrador", "52998224725", LocalDate.of(1980, 1, 1), null,
                "admin-concorrencia@sgcs.test", "admin-concorrencia", "senhaAdmin123"));
        String token = authService.login(new LoginRequest("admin-concorrencia", "senhaAdmin123")).token();
        String corpo = """
                {"titulo":"Reunião simultânea","tipo":"REUNIAO","publicoAlvo":null,
                 "dataInicio":"2026-11-20","horarioInicio":"14:00","dataFim":"2026-11-20",
                 "horarioFim":"15:00","diaInteiro":false,"local":null,"descricao":null,
                 "visibilidade":"PUBLICO"}
                """;
        CountDownLatch inicio = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var tarefas = List.of(1, 2).stream().map(ignorado -> executor.submit(() -> {
                inicio.await();
                return mockMvc.perform(post("/api/eventos")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON).content(corpo))
                        .andReturn().getResponse().getStatus();
            })).toList();
            inicio.countDown();
            List<Integer> status = tarefas.stream().map(tarefa -> {
                try { return tarefa.get(); }
                catch (Exception exception) { throw new RuntimeException(exception); }
            }).sorted().toList();
            assertEquals(List.of(201, 409), status);
        } finally {
            executor.shutdownNow();
        }
        assertEquals(1, eventoRepository.count());
    }

    @TestConfiguration
    static class FixedClockConfig {
        @Bean @Primary
        Clock institutionalClockForConcurrencyTests() {
            return Clock.fixed(Instant.parse("2026-11-03T13:30:00Z"), ZoneId.of("America/Sao_Paulo"));
        }
    }
}
