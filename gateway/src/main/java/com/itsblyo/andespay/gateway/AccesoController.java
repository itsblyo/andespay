package com.itsblyo.andespay.gateway;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@RestController
class AccesoController {

    private final Propiedades propiedades;
    private final JwtEncoder emisor;
    private final PasswordEncoder codificador;
    private final String claveCodificada;

    AccesoController(Propiedades propiedades, JwtEncoder emisor, PasswordEncoder codificador) {
        this.propiedades = propiedades;
        this.emisor = emisor;
        this.codificador = codificador;
        this.claveCodificada = codificador.encode(propiedades.demo().clave());
    }

    record Credenciales(@NotBlank String usuario, @NotBlank String clave) {
    }

    record Token(String token, long venceEnSegundos) {
    }

    @PostMapping("/auth/token")
    Mono<Token> entrar(@Valid @RequestBody Credenciales c) {
        // BCrypt es lento a propósito: se saca del hilo que atiende las peticiones
        return Mono.fromCallable(() -> emitir(c)).subscribeOn(Schedulers.boundedElastic());
    }

    private Token emitir(Credenciales c) {
        boolean clave = codificador.matches(c.clave(), claveCodificada);
        if (!clave || !propiedades.demo().usuario().equals(c.usuario())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario o clave incorrectos");
        }
        var ahora = Instant.now();
        var duracion = propiedades.jwt().duracion();
        var datos = JwtClaimsSet.builder().issuer("andespay").subject(c.usuario())
                .issuedAt(ahora).expiresAt(ahora.plus(duracion)).build();
        var cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = emisor.encode(JwtEncoderParameters.from(cabecera, datos)).getTokenValue();
        return new Token(token, duracion.toSeconds());
    }
}
