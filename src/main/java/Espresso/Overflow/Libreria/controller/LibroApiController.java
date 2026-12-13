
package Espresso.Overflow.Libreria.controller;

import Espresso.Overflow.Libreria.model.Libro;
import Espresso.Overflow.Libreria.repository.LibroRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/libros")
@Tag(name = "Libros", description = "API pública del catálogo")
public class LibroApiController {

    private final LibroRepository libroRepository;

    public LibroApiController(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    @GetMapping
    @Operation(summary = "Listar todos los libros")
    public List<LibroDto> listarLibros() {

        return libroRepository.findAll()
                .stream()
                .map(LibroDto::desdeLibro)
                .toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consultar un libro por ID")
    public LibroDto obtenerLibro(@PathVariable Long id) {

        Libro libro = libroRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Libro no encontrado"
                ));

        return LibroDto.desdeLibro(libro);
    }

    public record LibroDto(
            Long id,
            String titulo,
            String autor,
            String descripcion,
            Boolean disponible
    ) {
        public static LibroDto desdeLibro(Libro libro) {
            return new LibroDto(
                    libro.getId(),
                    libro.getTitulo(),
                    libro.getAutor(),
                    libro.getDescripcion(),
                    libro.getDisponible()
            );
        }
    }
}
