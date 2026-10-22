package com.ejemplo.articulos.controller; // Paquete donde se define el controlador REST

// Importamos la entidad Articulo para usarla como tipo de dato en las respuestas
import com.ejemplo.articulos.model.Articulo;
// Importamos el DTO con el resumen del inventario
import com.ejemplo.articulos.dto.EstadisticasDTO;
// Importamos la interfaz de servicio que contiene la lógica de negocio
import com.ejemplo.articulos.service.ArticuloService;
// Importamos @Valid para que Spring revise las anotaciones de validación de la entidad
import jakarta.validation.Valid;
// Importamos HttpStatus para indicar códigos HTTP explícitos (ej.: 201 Created)
import org.springframework.http.HttpStatus;
// Importamos ResponseEntity para construir respuestas HTTP más expresivas
import org.springframework.http.ResponseEntity;
// Importamos anotaciones de Spring MVC para mapear rutas y parámetros
import org.springframework.web.bind.annotation.*; // Importamos todas las anotaciones REST

import java.util.List; // Usamos List para devolver colecciones de artículos

/**
 * Controlador REST que expone endpoints para gestionar Articulos.
 * Recibe las solicitudes HTTP y delega la lógica en la capa de servicio.
 * Los errores (404, 400, 409) los resuelve ManejadorGlobalDeErrores.
 */
@CrossOrigin(origins = "*") // Permite solicitudes desde cualquier origen (útil para pruebas con frontends locales)
@RestController // Indica que esta clase es un controlador REST (retorna JSON por defecto)
@RequestMapping("/api/articulos") // Prefijo común para todas las rutas de este controlador
public class ArticuloController { // Declaración de la clase pública del controlador

    // Atributo que hace referencia al servicio de Articulo
    private final ArticuloService articuloService; // Dependencia hacia la capa de servicio

    /**
     * Constructor que recibe e inyecta la implementación de ArticuloService.
     * Spring se encarga de proporcionar la instancia concreta.
     */
    public ArticuloController(ArticuloService articuloService) { // Constructor con inyección de dependencias
        this.articuloService = articuloService; // Asignamos el servicio recibido al atributo interno
    } // Fin del constructor

    // ======================
    // Endpoints CRUD básicos
    // ======================

    /**
     * Endpoint GET para listar todos los artículos.
     * URL: GET /api/articulos
     */
    @GetMapping // Indica que este método responde a solicitudes HTTP GET en la ruta base
    public List<Articulo> listar() { // Devuelve una lista de Articulo en formato JSON
        return articuloService.listarArticulos(); // Delegamos al servicio la obtención de todos los artículos
    } // Fin de listar

    /**
     * Endpoint GET para obtener un artículo por su ID.
     * URL: GET /api/articulos/{id}
     */
    @GetMapping("/{id}") // Indica que la ruta incluye un parámetro de path llamado id
    public ResponseEntity<Articulo> obtenerPorId(@PathVariable Long id) { // @PathVariable vincula el id de la URL con el parámetro
        return articuloService.obtenerArticuloPorId(id) // Llamamos al servicio para buscar el artículo
                .map(ResponseEntity::ok) // Si el artículo existe, devolvemos 200 OK con el cuerpo
                .orElse(ResponseEntity.notFound().build()); // Si no existe, devolvemos 404 Not Found
    } // Fin de obtenerPorId

    /**
     * Endpoint POST para crear un nuevo artículo.
     * URL: POST /api/articulos
     * Si los datos no son válidos responde 400 con el detalle por campo.
     */
    @PostMapping // Indica que este método responde a solicitudes HTTP POST en la ruta base
    @ResponseStatus(HttpStatus.CREATED) // Un alta exitosa devuelve 201 Created
    public Articulo crear(@Valid @RequestBody Articulo articulo) { // @Valid dispara las validaciones de la entidad
        return articuloService.guardarArticulo(articulo); // Delegamos al servicio la lógica de guardado
    } // Fin de crear

    /**
     * Endpoint PUT para actualizar un artículo existente por ID.
     * URL: PUT /api/articulos/{id}
     * Si el ID no existe, el servicio lanza una excepción que se traduce en 404.
     */
    @PutMapping("/{id}") // Ruta que incluye el ID del artículo a actualizar
    public Articulo actualizar(@PathVariable Long id, @Valid @RequestBody Articulo articulo) {
        return articuloService.actualizarArticulo(id, articulo); // Delegamos al servicio la actualización
    } // Fin de actualizar

    /**
     * Endpoint DELETE para eliminar un artículo por ID.
     * URL: DELETE /api/articulos/{id}
     */
    @DeleteMapping("/{id}") // Ruta que incluye el ID del artículo a eliminar
    public ResponseEntity<Void> eliminar(@PathVariable Long id) { // Usamos ResponseEntity<Void> porque no devolvemos cuerpo
        articuloService.eliminarArticulo(id); // Delegamos al servicio (lanza 404 si no existe)
        return ResponseEntity.noContent().build(); // Devolvemos 204 No Content indicando que se eliminó correctamente
    } // Fin de eliminar

    // ======================
    // Endpoint de búsqueda con filtros
    // ======================

    /**
     * Endpoint GET para buscar artículos aplicando filtros opcionales.
     * Todos los parámetros se pueden combinar libremente (o no mandar ninguno).
     * URL base: GET /api/articulos/buscar
     *
     * Ejemplos de uso:
     * - /api/articulos/buscar?nombre=mouse
     * - /api/articulos/buscar?minPrecio=1000&maxPrecio=5000
     * - /api/articulos/buscar?nombre=monitor&minPrecio=20000
     * - /api/articulos/buscar?categoria=Computación&soloConStock=true&orden=precio,desc
     */
    @GetMapping("/buscar") // Ruta específica para la búsqueda con filtros
    public List<Articulo> buscar(
            @RequestParam(required = false) String nombre,       // Texto a buscar en el nombre
            @RequestParam(required = false) String categoria,    // Categoría exacta
            @RequestParam(required = false) Double minPrecio,    // Precio mínimo
            @RequestParam(required = false) Double maxPrecio,    // Precio máximo
            @RequestParam(required = false) Boolean soloConStock, // true = solo con stock > 0
            @RequestParam(required = false) String orden         // Ej.: "precio,asc", "nombre,desc"
    ) { // Inicio del método buscar
        // El servicio combina solo los filtros que vinieron con valor
        return articuloService.buscar(nombre, categoria, minPrecio, maxPrecio, soloConStock, orden);
    } // Fin del método buscar

    // ======================
    // Endpoints extra
    // ======================

    /**
     * Devuelve las categorías distintas cargadas.
     * URL: GET /api/articulos/categorias
     */
    @GetMapping("/categorias") // Ruta fija: Spring la prioriza sobre /{id}
    public List<String> categorias() {
        return articuloService.listarCategorias(); // Delegamos al servicio
    } // Fin de categorias

    /**
     * Devuelve un resumen del inventario.
     * URL: GET /api/articulos/estadisticas
     */
    @GetMapping("/estadisticas") // Ruta fija: Spring la prioriza sobre /{id}
    public EstadisticasDTO estadisticas() {
        return articuloService.obtenerEstadisticas(); // Delegamos al servicio
    } // Fin de estadisticas

    /**
     * Suma o resta unidades al stock de un artículo.
     * URL: PATCH /api/articulos/{id}/stock?cantidad=5   (ingreso de 5 unidades)
     *      PATCH /api/articulos/{id}/stock?cantidad=-2  (salida de 2 unidades)
     * Responde 409 si el stock quedaría negativo.
     */
    @PatchMapping("/{id}/stock") // PATCH: modificación parcial del recurso
    public Articulo ajustarStock(@PathVariable Long id, @RequestParam int cantidad) {
        return articuloService.ajustarStock(id, cantidad); // Delegamos al servicio
    } // Fin de ajustarStock
} // Fin de la clase ArticuloController
