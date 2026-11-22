package br.com.centrosocial.sgcs.Config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AtendimentoRestritoWebConfig implements WebMvcConfigurer {
    private final AtendimentoRestritoAuditInterceptor interceptor;

    public AtendimentoRestritoWebConfig(AtendimentoRestritoAuditInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor)
                .addPathPatterns("/api/atendimentos-restritos/**", "/api/tipos-atendimento-restrito/**");
    }
}
