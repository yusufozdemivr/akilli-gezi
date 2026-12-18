package com.akilligezi.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger UI'da sağ üstteki "Authorize" düğmesine login'den dönen token yapıştırılır. */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Akıllı Gezi Platformu API", version = "v1",
                description = "Tarih ve Turizm Odaklı Akıllı Gezi Platformu - REST API"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
