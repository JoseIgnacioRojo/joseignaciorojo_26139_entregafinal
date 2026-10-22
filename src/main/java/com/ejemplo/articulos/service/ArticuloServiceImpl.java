package com.ejemplo.articulos.service; // Paquete donde se implementa la lógica de negocio

// Importamos la entidad Articulo
import com.ejemplo.articulos.model.Articulo;
// Importamos el DTO con el resumen del inventario
import com.ejemplo.articulos.dto.EstadisticasDTO;
// Importamos las excepciones propias del dominio
import com.ejemplo.articulos.exception.ArticuloNoEncontradoException;
import com.ejemplo.articulos.exception.StockInsuficienteException;
// Importamos el repositorio que accede a la base de datos
import com.ejemplo.articulos.repository.ArticuloRepository;
// Importamos los filtros combinables
import com.ejemplo.articulos.repository.ArticuloSpecifications;
// Sort indica el orden de los resultados; Specification combina condiciones del WHERE
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
// Importamos la anotación Service para marcar esta clase como servicio de Spring
import org.springframework.stereotype.Service;
// Transactional agrupa las operaciones en una transacción de base de datos
import org.springframework.transaction.annotation.Transactional;

import java.util.List;     // List se usa para manejar colecciones de Articulo
import java.util.Objects;  // Utilidades para trabajar con valores que pueden ser null
import java.util.Optional; // Optional se usa para manejar posibles valores nulos de forma segura
import java.util.Set;      // Conjunto de campos por los que se permite ordenar

/**
 * Implementación concreta de la interfaz ArticuloService.
 * Aquí se orquesta la lógica de negocio usando el repositorio.
 */
@Service // Indica a Spring que esta clase es un servicio y debe ser gestionada como bean
@Transactional(readOnly = true) // Por defecto, todos los métodos son de solo lectura
public class ArticuloServiceImpl implements ArticuloService { // La clase implementa la interfaz ArticuloService

    // Campos por los que el cliente puede ordenar (evita errores si mandan cualquier cosa)
    private static final Set<String> CAMPOS_ORDENABLES = Set.of("nombre", "precio", "stock", "categoria", "fechaCreacion");

    // Un artículo con esta cantidad de unidades o menos se considera "stock bajo"
    private static final int UMBRAL_STOCK_BAJO = 5;

    // Atributo privado que referencia al repositorio de Articulo
    private final ArticuloRepository articuloRepository; // Dependencia hacia la capa de acceso a datos

    /**
     * Constructor que recibe el repositorio como dependencia.
     * Spring inyectará automáticamente una instancia de ArticuloRepository.
     */
    public ArticuloServiceImpl(ArticuloRepository articuloRepository) { // Constructor con inyección de dependencias
        this.articuloRepository = articuloRepository; // Asignamos el repositorio recibido al atributo interno
    } // Fin del constructor

    // ======================
    // Implementación de métodos CRUD
    // ======================

    @Override // Indica que estamos sobrescribiendo un método de la interfaz
    public List<Articulo> listarArticulos() { // Devuelve una lista con todos los artículos
        return articuloRepository.findAll(Sort.by("nombre")); // Todos los registros, ordenados por nombre
    } // Fin de listarArticulos

    @Override // Implementación del método para obtener un artículo por ID
    public Optional<Articulo> obtenerArticuloPorId(Long id) { // Recibe el ID del artículo a buscar
        return articuloRepository.findById(id); // Devuelve un Optional con el artículo si existe
    } // Fin de obtenerArticuloPorId

    @Override // Implementación del método para guardar un nuevo artículo
    @Transactional // Escritura: anulamos el readOnly de la clase
    public Articulo guardarArticulo(Articulo articulo) { // Recibe el artículo a guardar
        articulo.setId(null); // Ignoramos un id que venga en el JSON: siempre es un alta nueva
        normalizar(articulo); // Limpiamos espacios y textos vacíos
        return articuloRepository.save(articulo); // Usa save para insertar el registro en la base de datos
    } // Fin de guardarArticulo

    @Override // Implementación del método para actualizar un artículo existente
    @Transactional // Escritura: anulamos el readOnly de la clase
    public Articulo actualizarArticulo(Long id, Articulo datos) { // Recibe el ID y los nuevos datos del artículo
        // Buscamos el artículo existente; si no está, lanzamos 404
        Articulo existente = articuloRepository.findById(id)
                .orElseThrow(() -> new ArticuloNoEncontradoException(id));
        normalizar(datos); // Limpiamos los datos recibidos
        // Copiamos campo por campo sobre la entidad existente.
        // Así no perdemos la fecha de creación ni otros datos que no vienen en el JSON.
        existente.setNombre(datos.getNombre());           // Nombre
        existente.setDescripcion(datos.getDescripcion()); // Descripción
        existente.setPrecio(datos.getPrecio());           // Precio
        existente.setImagen(datos.getImagen());           // Imagen
        existente.setCategoria(datos.getCategoria());     // Categoría
        if (datos.getStock() != null) { // El stock solo se cambia si vino informado
            existente.setStock(datos.getStock()); // Stock
        }
        return articuloRepository.save(existente); // save actualiza el registro cuando el ID ya existe
    } // Fin de actualizarArticulo

    @Override // Implementación del método para eliminar un artículo por ID
    @Transactional // Escritura: anulamos el readOnly de la clase
    public void eliminarArticulo(Long id) { // Recibe el ID del artículo a eliminar
        if (!articuloRepository.existsById(id)) { // Si no existe...
            throw new ArticuloNoEncontradoException(id); // ...respondemos 404
        }
        articuloRepository.deleteById(id); // Delegamos en el repositorio la eliminación del registro
    } // Fin de eliminarArticulo

    // ======================
    // Implementación de métodos de búsqueda con filtros
    // ======================

    @Override // Búsqueda general con filtros opcionales y orden
    public List<Articulo> buscar(String nombre, String categoria, Double minPrecio, Double maxPrecio,
                                 Boolean soloConStock, String orden) {
        // Validamos que el rango tenga sentido
        if (minPrecio != null && maxPrecio != null && minPrecio > maxPrecio) {
            throw new IllegalArgumentException("El precio mínimo no puede ser mayor que el máximo");
        }
        // Combinamos todas las condiciones; las que son null se ignoran solas
        Specification<Articulo> filtro = Specification.allOf(
                ArticuloSpecifications.nombreContiene(nombre),
                ArticuloSpecifications.categoriaIgual(categoria),
                ArticuloSpecifications.precioDesde(minPrecio),
                ArticuloSpecifications.precioHasta(maxPrecio),
                ArticuloSpecifications.conStock(soloConStock)
        );
        return articuloRepository.findAll(filtro, armarOrden(orden)); // Ejecutamos la consulta
    } // Fin de buscar

    @Override // Implementación del filtro por nombre
    public List<Articulo> buscarPorNombre(String nombre) { // Recibe texto a buscar dentro del nombre
        return articuloRepository.findByNombreContainingIgnoreCase(nombre); // Llama al método del repositorio
    } // Fin de buscarPorNombre

    @Override // Implementación del filtro por precio mínimo
    public List<Articulo> buscarPorPrecioMinimo(Double precioMinimo) { // Recibe el valor mínimo de precio
        return articuloRepository.findByPrecioGreaterThanEqual(precioMinimo); // Devuelve artículos con precio >= mínimo
    } // Fin de buscarPorPrecioMinimo

    @Override // Implementación del filtro por precio máximo
    public List<Articulo> buscarPorPrecioMaximo(Double precioMaximo) { // Recibe el valor máximo de precio
        return articuloRepository.findByPrecioLessThanEqual(precioMaximo); // Devuelve artículos con precio <= máximo
    } // Fin de buscarPorPrecioMaximo

    @Override // Implementación del filtro por rango de precios
    public List<Articulo> buscarPorPrecioEntre(Double precioMinimo, Double precioMaximo) { // Recibe límites del rango
        return articuloRepository.findByPrecioBetween(precioMinimo, precioMaximo); // Devuelve artículos dentro del rango
    } // Fin de buscarPorPrecioEntre

    @Override // Implementación del filtro combinado por nombre y rango de precio
    public List<Articulo> buscarPorNombreYPrecioEntre(String nombre, Double precioMinimo, Double precioMaximo) {
        // Llama al método del repositorio que combina el filtro de nombre parcial y el rango de precios
        return articuloRepository.findByNombreContainingIgnoreCaseAndPrecioBetween(nombre, precioMinimo, precioMaximo);
    } // Fin de buscarPorNombreYPrecioEntre

    // ======================
    // Funciones extra
    // ======================

    @Override // Lista de categorías distintas
    public List<String> listarCategorias() {
        return articuloRepository.findAll().stream() // Recorremos todos los artículos
                .map(Articulo::getCategoria)          // Nos quedamos con la categoría
                .filter(Objects::nonNull)             // Descartamos los que no tienen
                .distinct()                           // Sin repetidos
                .sorted(String.CASE_INSENSITIVE_ORDER) // Orden alfabético
                .toList();                            // Lista inmodificable (Java 16+)
    } // Fin de listarCategorias

    @Override // Resumen del inventario
    public EstadisticasDTO obtenerEstadisticas() {
        List<Articulo> todos = articuloRepository.findAll(); // Traemos todo una sola vez
        long totalUnidades = 0;     // Acumulador de unidades
        double valorInventario = 0; // Acumulador de precio × stock
        double sumaPrecios = 0;     // Acumulador para el promedio
        long sinStock = 0;          // Contador de artículos agotados
        long stockBajo = 0;         // Contador de artículos con pocas unidades
        for (Articulo a : todos) { // Recorremos cada artículo
            int stock = a.getStock() == null ? 0 : a.getStock(); // Filas viejas pueden tener stock null
            double precio = a.getPrecio() == null ? 0 : a.getPrecio(); // Por las dudas
            totalUnidades += stock;              // Sumamos unidades
            valorInventario += precio * stock;   // Sumamos valor
            sumaPrecios += precio;               // Sumamos precio
            if (stock == 0) {                    // Agotado
                sinStock++;
            } else if (stock <= UMBRAL_STOCK_BAJO) { // Quedan pocas unidades
                stockBajo++;
            }
        }
        double promedio = todos.isEmpty() ? 0 : sumaPrecios / todos.size(); // Evitamos dividir por cero
        long categorias = listarCategorias().size(); // Cantidad de categorías distintas
        return new EstadisticasDTO(todos.size(), totalUnidades, valorInventario, promedio, sinStock, stockBajo, categorias);
    } // Fin de obtenerEstadisticas

    @Override // Movimiento de stock
    @Transactional // Escritura: anulamos el readOnly de la clase
    public Articulo ajustarStock(Long id, int cantidad) {
        Articulo articulo = articuloRepository.findById(id) // Buscamos el artículo
                .orElseThrow(() -> new ArticuloNoEncontradoException(id)); // 404 si no existe
        int actual = articulo.getStock() == null ? 0 : articulo.getStock(); // Stock actual (null = 0)
        int nuevo = actual + cantidad; // Aplicamos el movimiento
        if (nuevo < 0) { // No puede quedar negativo
            throw new StockInsuficienteException(actual, -cantidad); // 409 Conflict
        }
        articulo.setStock(nuevo); // Actualizamos el stock
        return articuloRepository.save(articulo); // Guardamos y devolvemos el artículo actualizado
    } // Fin de ajustarStock

    // ======================
    // Métodos auxiliares
    // ======================

    /**
     * Convierte un texto como "precio,desc" en un Sort de Spring Data.
     * Si el campo no está permitido, ordena por nombre ascendente.
     */
    private Sort armarOrden(String orden) {
        if (orden == null || orden.isBlank()) { // Sin orden pedido
            return Sort.by("nombre"); // Orden por defecto
        }
        String[] partes = orden.split(","); // Separamos campo y dirección
        String campo = partes[0].trim(); // Campo pedido
        if (!CAMPOS_ORDENABLES.contains(campo)) { // Si no es un campo permitido...
            throw new IllegalArgumentException("No se puede ordenar por '" + campo + "'. Opciones: " + CAMPOS_ORDENABLES);
        }
        boolean descendente = partes.length > 1 && partes[1].trim().equalsIgnoreCase("desc"); // ¿Descendente?
        Sort sort = Sort.by(descendente ? Sort.Direction.DESC : Sort.Direction.ASC, campo); // Orden principal
        return sort.and(Sort.by("id")); // Desempate por id para que el orden sea estable
    } // Fin de armarOrden

    /**
     * Quita espacios sobrantes y convierte textos vacíos en null.
     * Así " " no queda guardado como categoría o imagen.
     */
    private void normalizar(Articulo articulo) {
        articulo.setNombre(limpiar(articulo.getNombre()));           // Nombre
        articulo.setDescripcion(limpiar(articulo.getDescripcion())); // Descripción
        articulo.setImagen(limpiar(articulo.getImagen()));           // Imagen
        articulo.setCategoria(limpiar(articulo.getCategoria()));     // Categoría
    } // Fin de normalizar

    /**
     * Devuelve el texto sin espacios en los extremos, o null si queda vacío.
     */
    private String limpiar(String texto) {
        if (texto == null) { // Nada que limpiar
            return null;
        }
        String limpio = texto.trim(); // Sacamos espacios
        return limpio.isEmpty() ? null : limpio; // Vacío → null
    } // Fin de limpiar
} // Fin de la clase ArticuloServiceImpl
