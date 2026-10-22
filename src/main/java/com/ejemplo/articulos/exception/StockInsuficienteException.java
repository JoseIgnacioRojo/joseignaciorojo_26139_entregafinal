package com.ejemplo.articulos.exception; // Paquete de las excepciones propias de la app

/**
 * Se lanza cuando un movimiento de stock dejaría la cantidad en negativo.
 * El ManejadorGlobalDeErrores la transforma en una respuesta 409 Conflict.
 */
public class StockInsuficienteException extends RuntimeException { // No chequeada: no obliga a usar try/catch

    /**
     * Construye la excepción indicando el stock actual y la cantidad pedida.
     */
    public StockInsuficienteException(int stockActual, int cantidadPedida) { // Datos para armar el mensaje
        super("Stock insuficiente: hay " + stockActual + " unidades y se intentó descontar " + cantidadPedida);
    } // Fin del constructor
} // Fin de la clase StockInsuficienteException
