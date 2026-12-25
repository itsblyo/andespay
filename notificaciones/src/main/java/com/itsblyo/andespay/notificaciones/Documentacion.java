package com.itsblyo.andespay.notificaciones;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "AndesPay · Notificaciones", version = "1.0", description = "Avisos para el cliente"),
        security = @SecurityRequirement(name = "acceso"))
@SecurityScheme(name = "acceso", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class Documentacion {
}
