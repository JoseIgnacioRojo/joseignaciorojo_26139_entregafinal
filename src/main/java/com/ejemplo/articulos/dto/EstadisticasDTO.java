package com.ejemplo.articulos.dto; // Paquete de los objetos de transferencia de datos (DTO)

/**
 * Resumen del inventario que devuelve GET /api/articulos/estadisticas.
 * Es un record de Java 17: genera solo constructor, getters, equals y toString,
 * y Jackson lo serializa a JSON con estos mismos nombres de campo.
 *
 * @param totalArticulos  cantidad de artículos distintos cargados
 * @param totalUnidades   suma del stock de todos los artículos
 * @param valorInventario suma de precio × stock
 * @param precioPromedio  promedio simple de los precios (0 si no hay artículos)
 * @param sinStock        cantidad de artículos con stock 0
 * @param stockBajo       cantidad de artículos con stock entre 1 y el umbral de stock bajo
 * @param categorias      cantidad de categorías distintas
 */
public record EstadisticasDTO(
        long totalArticulos,
        long totalUnidades,
        double valorInventario,
        double precioPromedio,
        long sinStock,
        long stockBajo,
        long categorias
) {
} // Fin del record EstadisticasDTO
