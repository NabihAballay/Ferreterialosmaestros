package cl.ferreteria.losmaestros.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ConfiguracionOpenApi {

    @Bean
    OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Ferretería Los Maestros")
                        .version("1.0.0")
                        .description("""
                                API de catálogo y pedidos. Los productos y categorías son públicos.
                                Regístrate en /api/auth/register o inicia sesión en /api/auth/login y utiliza
                                Authorize con el token Bearer recibido. Los cambios de catálogo y estado
                                de pedidos requieren el rol ADMIN.
                                """))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token JWT devuelto por POST /api/auth/register o /api/auth/login.")));
    }
}
