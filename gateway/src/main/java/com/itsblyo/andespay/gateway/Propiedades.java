package com.itsblyo.andespay.gateway;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("andespay")
public record Propiedades(@NotNull Jwt jwt, @NotNull Demo demo) {

    public record Jwt(@NotBlank @Size(min = 32) String secreto, @NotNull Duration duracion) {
    }

    public record Demo(@NotBlank String usuario, @NotBlank @Size(min = 8) String clave) {
    }
}
