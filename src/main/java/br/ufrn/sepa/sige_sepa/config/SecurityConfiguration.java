package br.ufrn.sepa.sige_sepa.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/reservations/request").hasRole("REQUESTER")
                        .requestMatchers(HttpMethod.GET, "/api/reservations/my").hasRole("REQUESTER")
                        .requestMatchers(HttpMethod.GET, "/api/reservations").hasRole("RECEPTIONIST")
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/reservations/*/approve",
                                "/api/reservations/*/reject").hasRole("RECEPTIONIST")
                        .requestMatchers(HttpMethod.POST, "/api/reservations/*/cancel")
                        .hasAnyRole("REQUESTER", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.GET, "/api/rooms/*/availability")
                        .hasAnyRole("REQUESTER", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.POST, "/api/rooms").hasRole("RECEPTIONIST")
                        .requestMatchers(HttpMethod.GET, "/api/rooms").authenticated()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/requesters/*/regularity/regular",
                                "/api/requesters/*/regularity/pending").hasRole("REGISTRAR")
                        .requestMatchers(HttpMethod.POST, "/api/requesters/*/regularity/exception")
                        .hasAnyRole("RECEPTIONIST", "REGISTRAR")
                        .requestMatchers(HttpMethod.GET, "/api/requesters")
                        .hasAnyRole("RECEPTIONIST", "REGISTRAR")
                        .requestMatchers(HttpMethod.POST, "/api/admin/accounts").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(
                        jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder(@Value("${security.jwt.secret}") String secret) {
        SecretKey key = secretKey(secret);
        return new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(key));
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${security.jwt.secret}") String secret) {
        return NimbusJwtDecoder.withSecretKey(secretKey(secret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    private Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("role");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return authenticationConverter;
    }

    private SecretKey secretKey(String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET deve conter pelo menos 32 bytes.");
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }
}
