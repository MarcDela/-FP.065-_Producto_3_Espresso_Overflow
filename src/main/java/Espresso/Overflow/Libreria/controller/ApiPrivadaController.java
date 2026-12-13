package Espresso.Overflow.Libreria.controller;

import Espresso.Overflow.Libreria.model.Prestamo;
import Espresso.Overflow.Libreria.model.Usuario;
import Espresso.Overflow.Libreria.repository.PrestamoRepository;
import Espresso.Overflow.Libreria.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/privado")
@Tag(name = "API privada", description = "Consultas del usuario autenticado con JWT")
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
@SecurityRequirement(name = "bearerAuth")
public class ApiPrivadaController {

    private final UsuarioRepository usuarioRepository;
    private final PrestamoRepository prestamoRepository;

    public ApiPrivadaController(UsuarioRepository usuarioRepository,
                               PrestamoRepository prestamoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.prestamoRepository = prestamoRepository;
    }

    // DTO: no se incluye nunca el hash de la contrasena.
    public record PerfilDto(Long id, String nombre, String email, String rol) { }

    // DTO: evita devolver las entidades JPA completas y sus relaciones.
    public record PrestamoDto(Long id, Long libroId, String tituloLibro,
                              LocalDate fechaPrestamo, LocalDate fechaDevolucion) { }

    @GetMapping("/perfil")
    @Operation(summary = "Consultar el perfil del usuario autenticado")
    public PerfilDto perfil(@AuthenticationPrincipal Jwt jwt) {
        Usuario usuario = usuarioActual(jwt);
        return new PerfilDto(usuario.getId(), usuario.getNombre(),
                usuario.getEmail(), usuario.getRol());
    }

    @GetMapping("/prestamos")
    @Transactional(readOnly = true)
    @Operation(summary = "Consultar mis prestamos")
    public List<PrestamoDto> misPrestamos(@AuthenticationPrincipal Jwt jwt) {
        Usuario usuario = usuarioActual(jwt);
        return prestamoRepository.findByUsuarioId(usuario.getId()).stream()
                .map(this::aDto)
                .toList();
    }

    @GetMapping("/prestamos/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Consultar uno de mis prestamos por ID")
    public PrestamoDto miPrestamo(@AuthenticationPrincipal Jwt jwt,
                                 @PathVariable Long id) {
        Usuario usuario = usuarioActual(jwt);
        Prestamo prestamo = prestamoRepository.findById(id)
                .filter(p -> p.getUsuario() != null
                        && usuario.getId().equals(p.getUsuario().getId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Prestamo no encontrado"));
        return aDto(prestamo);
    }

    private Usuario usuarioActual(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Token JWT no valido");
        }
        return usuarioRepository.findByEmailIgnoreCase(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "El usuario del token no existe"));
    }

    private PrestamoDto aDto(Prestamo prestamo) {
        return new PrestamoDto(
                prestamo.getId(),
                prestamo.getLibro().getId(),
                prestamo.getLibro().getTitulo(),
                prestamo.getFechaPrestamo(),
                prestamo.getFechaDevolucion()
        );
    }
}
