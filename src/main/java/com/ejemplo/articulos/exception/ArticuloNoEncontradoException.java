package com.ejemplo.articulos.exception; // Paquete de las excepciones propias de la app

/**
 * Se lanza cuando se pide un artículo por ID y no existe.
 * El ManejadorGlobalDeErrores la transforma en una respuesta 404 Not Found.
 */
public class ArticuloNoEncontradoException extends RuntimeException { // No chequeada: no obliga a usar try/catch

    /**
     * Construye la excepción con un mensaje que incluye el ID buscado.
     */
    public ArticuloNoEncontradoException(Long id) { // Recibe el ID que no se encontró
        super("No existe un artículo con id " + id); // Mensaje que verá el cliente
    } // Fin del constructor
} // Fin de la clase ArticuloNoEncontradoException
