package br.ucsal.monitoria.autenticacao.config;

import br.ucsal.monitoria.autenticacao.security.GatewayOnlyFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger em /swagger-ui.html. No "Authorize" informe o token JWT e a X-Gateway-Key. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("ms-autenticacao - Sistema de Monitoria").version("1.0")
                        .description("Microservico de autenticacao (JWT), usuarios e perfis de acesso"))
                .components(new Components()
                        .addSecuritySchemes("jwt", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"))
                        .addSecuritySchemes("gatewayKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER)
                                .name(GatewayOnlyFilter.HEADER)))
                .addSecurityItem(new SecurityRequirement().addList("jwt").addList("gatewayKey"));
    }
}
