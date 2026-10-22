package com.ejemplo.articulos.repository; // Paquete del acceso a datos

// Importamos la entidad sobre la que se arman los filtros
import com.ejemplo.articulos.model.Articulo;
// Specification representa un "pedazo" de WHERE que se puede combinar con and()/or()
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros reutilizables para buscar artículos.
 *
 * Cada método devuelve una condición. Si el valor del filtro viene vacío devolvemos null,
 * y Spring Data simplemente ignora esa condición al combinarlas con and().
 * Así cualquier combinación de filtros funciona sin escribir un método por cada caso.
 */
public final class ArticuloSpecifications { // Clase utilitaria: solo métodos estáticos

    private ArticuloSpecifications() { // Constructor privado: no se instancia
    } // Fin del constructor

    /**
     * El nombre contiene el texto indicado (sin distinguir mayúsculas/minúsculas).
     */
    public static Specification<Articulo> nombreContiene(String texto) {
        if (texto == null || texto.isBlank()) { // Sin texto no filtramos
            return null; // null = condición ignorada
        }
        String patron = "%" + texto.trim().toLowerCase() + "%"; // Patrón para LIKE
        // WHERE lower(nombre) LIKE '%texto%'
        return (root, query, cb) -> cb.like(cb.lower(root.get("nombre")), patron);
    } // Fin de nombreContiene

    /**
     * La categoría es exactamente la indicada (sin distinguir mayúsculas/minúsculas).
     */
    public static Specification<Articulo> categoriaIgual(String categoria) {
        if (categoria == null || categoria.isBlank()) { // Sin categoría no filtramos
            return null; // Condición ignorada
        }
        String valor = categoria.trim().toLowerCase(); // Normalizamos el valor buscado
        // WHERE lower(categoria) = 'valor'
        return (root, query, cb) -> cb.equal(cb.lower(root.get("categoria")), valor);
    } // Fin de categoriaIgual

    /**
     * El precio es mayor o igual al mínimo.
     */
    public static Specification<Articulo> precioDesde(Double minimo) {
        if (minimo == null) { // Sin mínimo no filtramos
            return null; // Condición ignorada
        }
        // WHERE precio >= minimo
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("precio"), minimo);
    } // Fin de precioDesde

    /**
     * El precio es menor o igual al máximo.
     */
    public static Specification<Articulo> precioHasta(Double maximo) {
        if (maximo == null) { // Sin máximo no filtramos
            return null; // Condición ignorada
        }
        // WHERE precio <= maximo
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("precio"), maximo);
    } // Fin de precioHasta

    /**
     * Solo artículos con al menos una unidad en stock (si soloConStock es true).
     */
    public static Specification<Articulo> conStock(Boolean soloConStock) {
        if (soloConStock == null || !soloConStock) { // Si no se pidió, no filtramos
            return null; // Condición ignorada
        }
        // WHERE stock > 0
        return (root, query, cb) -> cb.greaterThan(root.get("stock"), 0);
    } // Fin de conStock
} // Fin de la clase ArticuloSpecifications
