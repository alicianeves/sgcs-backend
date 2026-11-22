package br.com.centrosocial.sgcs.Config;

import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.OperacaoAuditoriaRestrita;
import br.com.centrosocial.sgcs.Models.AtendimentoRestrito.ResultadoAuditoriaRestrita;
import br.com.centrosocial.sgcs.Service.AuditoriaAtendimentoRestritoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class AtendimentoRestritoAuditInterceptor implements HandlerInterceptor {
    private static final String CORRELATION_ATTRIBUTE =
            AtendimentoRestritoAuditInterceptor.class.getName() + ".correlation";
    private static final Pattern ATTENDANCE_ID = Pattern.compile("/api/atendimentos-restritos/(\\d+)(?:/.*)?$");

    private final AuditoriaAtendimentoRestritoService auditoriaService;

    public AtendimentoRestritoAuditInterceptor(AuditoriaAtendimentoRestritoService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String correlation = UUID.randomUUID().toString();
        request.setAttribute(CORRELATION_ATTRIBUTE, correlation);
        response.setHeader("X-Correlation-ID", correlation);
        if (request.getRequestURI().startsWith("/api/atendimentos-restritos")) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception exception) {
        Long atorId = authenticatedUserId();
        if (atorId == null) return;

        OperacaoAuditoriaRestrita operation = operationFor(request);
        if (operation == null) return;
        ResultadoAuditoriaRestrita result = response.getStatus() >= 400
                ? ResultadoAuditoriaRestrita.FALHA : ResultadoAuditoriaRestrita.SUCESSO;
        String correlation = (String) request.getAttribute(CORRELATION_ATTRIBUTE);
        try {
            auditoriaService.registrar(atorId, attendanceId(request.getRequestURI()), operation, result,
                    correlation, "HTTP_" + response.getStatus(), null);
        } catch (RuntimeException ignored) {
            // A auditoria nunca deve alterar a resposta nem expor informações da operação principal.
        }
    }

    private Long authenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) return null;
        Object claim = jwt.getClaim("pessoaId");
        return claim instanceof Number number ? number.longValue() : null;
    }

    private Long attendanceId(String uri) {
        Matcher matcher = ATTENDANCE_ID.matcher(uri);
        return matcher.matches() ? Long.valueOf(matcher.group(1)) : null;
    }

    private OperacaoAuditoriaRestrita operationFor(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if (uri.startsWith("/api/tipos-atendimento-restrito")) {
            if ("GET".equals(method) && uri.matches(".*/\\d+$")) return OperacaoAuditoriaRestrita.CONSULTAR_TIPO;
            if ("GET".equals(method)) return OperacaoAuditoriaRestrita.LISTAR_TIPOS;
            if ("POST".equals(method)) return OperacaoAuditoriaRestrita.CADASTRAR_TIPO;
            if ("PUT".equals(method)) return OperacaoAuditoriaRestrita.EDITAR_TIPO;
            if (uri.endsWith("/inativar")) return OperacaoAuditoriaRestrita.INATIVAR_TIPO;
            if (uri.endsWith("/reativar")) return OperacaoAuditoriaRestrita.REATIVAR_TIPO;
        }
        if (!uri.startsWith("/api/atendimentos-restritos")) return null;
        if (uri.endsWith("/pessoas")) return OperacaoAuditoriaRestrita.LISTAR_PESSOAS;
        if (uri.endsWith("/versoes")) return OperacaoAuditoriaRestrita.CONSULTAR_VERSOES;
        if (uri.endsWith("/auditoria")) return OperacaoAuditoriaRestrita.CONSULTAR_AUDITORIA;
        if ("POST".equals(method)) return OperacaoAuditoriaRestrita.CADASTRAR_ATENDIMENTO;
        if ("PUT".equals(method)) return OperacaoAuditoriaRestrita.EDITAR_ATENDIMENTO;
        if ("GET".equals(method) && attendanceId(uri) != null) {
            return OperacaoAuditoriaRestrita.CONSULTAR_ATENDIMENTO;
        }
        if ("GET".equals(method)) return OperacaoAuditoriaRestrita.LISTAR_ATENDIMENTOS;
        return null;
    }
}
