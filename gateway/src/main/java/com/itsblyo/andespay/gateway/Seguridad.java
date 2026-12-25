package com.itsblyo.andespay.gateway;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

@Configuration
class Seguridad {

    @Bean
    SecurityWebFilterChain reglas(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable) // API sin cookies
                .authorizeExchange(r -> r
                        .pathMatchers(HttpMethod.POST, "/auth/token").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/productos/**").permitAll()
                        .pathMatchers("/actuator/health/**", "/actuator/prometheus").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .build();
    }

    @Bean
    ReactiveJwtDecoder lectorJwt(Propiedades p) {
        return NimbusReactiveJwtDecoder.withSecretKey(clave(p)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    JwtEncoder emisorJwt(Propiedades p) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave(p)));
    }

    @Bean
    PasswordEncoder codificador() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    /** Límite por usuario; quien no inició sesión comparte el límite de su dirección IP. */
    @Bean
    KeyResolver porUsuario() {
        return peticion -> peticion.getPrincipal().map(Principal::getName)
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    var origen = peticion.getRequest().getRemoteAddress();
                    return origen == null ? "anonimo" : origen.getAddress().getHostAddress();
                }));
    }

    private static SecretKey clave(Propiedades p) {
        return new SecretKeySpec(p.jwt().secreto().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
