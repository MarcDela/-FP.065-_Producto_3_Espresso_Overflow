package Espresso.Overflow.Libreria.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Obtención de token JWT para la API")
public class ApiAuthController {

    private static final Duration DURACION_TOKEN = Duration.ofHours(1);

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;

    public ApiAuthController(UserDetailsService userDetailsService,
                             PasswordEncoder passwordEncoder,
                             JwtEncoder jwtEncoder) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
    }

    public record TokenRequest(String email, String password) { }

    public record TokenResponse(String accessToken, String tokenType, long expiresIn) { }

    @PostMapping("/token")
    @Operation(summary = "Generar un token JWT a partir de email y contraseña")
    public TokenResponse obtenerToken(@RequestBody TokenRequest solicitud) {
        if (solicitud == null || solicitud.email() == null
                || solicitud.email().isBlank() || solicitud.password() == null
                || solicitud.password().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debes proporcionar email y contraseña");
        }

        UserDetails usuario;
        try {
            usuario = userDetailsService.loadUserByUsername(solicitud.email().trim());
        } catch (UsernameNotFoundException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Credenciales incorrectas");
        }

        if (!passwordEncoder.matches(solicitud.password(), usuario.getPassword())
                || !usuario.isEnabled()
                || !usuario.isAccountNonLocked()
                || !usuario.isAccountNonExpired()
                || !usuario.isCredentialsNonExpired()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Credenciales incorrectas");
        }

        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("espresso-library")
                .subject(usuario.getUsername())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(DURACION_TOKEN))
                .claim("roles", usuario.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList())
                .build();

        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(cabecera, claims))
                .getTokenValue();

        return new TokenResponse(token, "Bearer", DURACION_TOKEN.toSeconds());
    }
}
