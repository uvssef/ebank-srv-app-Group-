package org.example.creditservice.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

// Ajoute le bouton "Authorize" dans Swagger pour choisir le role et le client
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Credit Service", version = "1.0"),
        security = {@SecurityRequirement(name = "role"), @SecurityRequirement(name = "client")})
@SecurityScheme(name = "role", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = CurrentUser.ROLE_HEADER, description = "CLIENT ou CONSEILLER")
@SecurityScheme(name = "client", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = CurrentUser.CUSTOMER_HEADER, description = "Identifiant du client, par exemple 1")
public class OpenApiConfig {
}
