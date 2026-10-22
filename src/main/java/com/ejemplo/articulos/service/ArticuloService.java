package com.ejemplo.articulos.service; // Paquete donde se define la capa de servicio

// Importamos la entidad Articulo que será manejada por el servicio
import com.ejemplo.articulos.model.Articulo;
// Importamos el DTO con el resumen del inventario
import com.ejemplo.articulos.dto.EstadisticasDTO;

import java.util.List;    // List se usa para devolver listas de artículos
import java.util.Optional; // Optional se usa para evitar null al buscar por ID

/**
 * Interfaz que define el contrato del servicio de Articulo.
 * Aquí solo declaramos qué operaciones ofrece la capa de negocio.
 */
public interface ArticuloService { // Declaración de la interfaz pública

    // ======================
    // Métodos CRUD básicos
    // ======================

    /**
     * Devuelve la lista completa de artículos almacenados.
     */
    List<Articulo> listarArticulos(); // Lista todos los registros de Articulo

    /**
     * Busca un artículo por su identificador único.
     */
    Optional<Articulo> obtenerArticuloPorId(Long id); // Devuelve un Optional con el artículo si existe

    /**
     * Guarda un nuevo artículo en la base de datos.
     */
    Articulo guardarArticulo(Articulo articulo); // Inserta un nuevo artículo

    /**
     * Actualiza un artículo existente identificado por su ID.
     * Lanza ArticuloNoEncontradoException si el ID no existe.
     */
    Articulo actualizarArticulo(Long id, Articulo articulo); // Actualiza los datos de un artículo existente

    /**
     * Elimina un artículo por su ID.
     * Lanza ArticuloNoEncontradoException si el ID no existe.
     */
    void eliminarArticulo(Long id); // Elimina un artículo dado su identificador

    // ======================
    // Métodos de búsqueda con filtros
    // ======================

    /**
     * Búsqueda general: todos los filtros son opcionales y se pueden combinar libremente.
     *
     * @param nombre       texto que debe aparecer en el nombre (o null)
     * @param categoria    categoría exacta (o null)
     * @param minPrecio    precio mínimo inclusive (o null)
     * @param maxPrecio    precio máximo inclusive (o null)
     * @param soloConStock true para traer solo artículos con stock mayor a 0
     * @param orden        campo y dirección, ej.: "precio,asc" o "nombre,desc" (o null)
     */
    List<Articulo> buscar(String nombre, String categoria, Double minPrecio, Double maxPrecio,
                          Boolean soloConStock, String orden); // Filtro combinado con orden

    /**
     * Busca artículos cuyo nombre contenga el texto indicado.
     */
    List<Articulo> buscarPorNombre(String nombre); // Filtro por nombre parcial

    /**
     * Busca artículos con un precio mayor o igual al valor mínimo.
     */
    List<Articulo> buscarPorPrecioMinimo(Double precioMinimo); // Filtro por precio mínimo

    /**
     * Busca artículos con un precio menor o igual al valor máximo.
     */
    List<Articulo> buscarPorPrecioMaximo(Double precioMaximo); // Filtro por precio máximo

    /**
     * Busca artículos con precio dentro de un rango dado.
     */
    List<Articulo> buscarPorPrecioEntre(Double precioMinimo, Double precioMaximo); // Filtro por rango de precios

    /**
     * Busca artículos que coincidan con un nombre parcial y además estén dentro de un rango de precios.
     */
    List<Articulo> buscarPorNombreYPrecioEntre(String nombre, Double precioMinimo, Double precioMaximo); // Filtro combinado

    // ======================
    // Funciones extra
    // ======================

    /**
     * Devuelve las categorías distintas cargadas, ordenadas alfabéticamente.
     */
    List<String> listarCategorias(); // Para armar el combo de categorías en el frontend

    /**
     * Calcula un resumen del inventario (totales, valor, sin stock, etc.).
     */
    EstadisticasDTO obtenerEstadisticas(); // Datos para el tablero del frontend

    /**
     * Suma o resta unidades al stock de un artículo.
     * Un valor positivo es un ingreso de mercadería; uno negativo, una venta o salida.
     * Lanza StockInsuficienteException si el stock quedaría negativo.
     */
    Articulo ajustarStock(Long id, int cantidad); // Movimiento de stock
} // Fin de la interfaz ArticuloService
