package br.com.centrosocial.sgcs.Service;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfidentialDataCryptoServiceTests {
    private static final String TEST_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void deveCriptografarComIvAleatorioESemExporTextoPuro() {
        ConfidentialDataCryptoService service = new ConfidentialDataCryptoService(TEST_KEY, new SecureRandom());

        String first = service.criptografar("contexto-1", "relato", 0, "conteúdo sigiloso");
        String second = service.criptografar("contexto-1", "relato", 0, "conteúdo sigiloso");

        assertTrue(first.startsWith("v1."));
        assertNotEquals(first, second);
        assertTrue(!first.contains("conteúdo sigiloso"));
        assertEquals("conteúdo sigiloso", service.descriptografar("contexto-1", "relato", 0, first));
    }

    @Test
    void deveVincularCifraAoContextoCampoEVersao() {
        ConfidentialDataCryptoService service = new ConfidentialDataCryptoService(TEST_KEY, new SecureRandom());
        String envelope = service.criptografar("contexto-1", "relato", 2, "relato protegido");

        assertThrows(IllegalStateException.class,
                () -> service.descriptografar("outro-contexto", "relato", 2, envelope));
        assertThrows(IllegalStateException.class,
                () -> service.descriptografar("contexto-1", "observacoes", 2, envelope));
        assertThrows(IllegalStateException.class,
                () -> service.descriptografar("contexto-1", "relato", 3, envelope));
    }

    @Test
    void deveGerarResumoDeterministicoSemExporPayload() {
        ConfidentialDataCryptoService service = new ConfidentialDataCryptoService(TEST_KEY, new SecureRandom());

        String first = service.resumoIdempotencia("payload canônico confidencial");
        String second = service.resumoIdempotencia("payload canônico confidencial");

        assertEquals(64, first.length());
        assertTrue(service.resumosIguais(first, second));
        assertTrue(!first.contains("confidencial"));
        assertNotEquals(first, service.resumoIdempotencia("outro payload"));
    }

    @Test
    void deveRecusarChaveAusenteOuComTamanhoIncorreto() {
        assertThrows(IllegalStateException.class,
                () -> new ConfidentialDataCryptoService("", new SecureRandom()));
        assertThrows(IllegalStateException.class,
                () -> new ConfidentialDataCryptoService("Y2hhdmUtY3VydGE=", new SecureRandom()));
    }
}
