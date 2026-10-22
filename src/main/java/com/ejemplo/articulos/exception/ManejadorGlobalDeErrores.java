package com.ejemplo.articulos.exception; // Paquete de las excepciones propias de la app

// Clases de Spring para armar respuestas HTTP
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
// Excepción que lanza Spring cuando falla @Valid
import org.springframework.web.bind.MethodArgumentNotValidException;
// Excepción que lanza Spring cuando un parámetro no tiene el tipo esperado (ej.: minPrecio=abc)
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
// Excepción que lanza Spring cuando el JSON del cuerpo no se puede leer
import org.springframework.http.converter.HttpMessageNotReadableException;
// Anotaciones para el manejo centralizado de errores
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime; // Momento en que ocurrió el error
import java.util.LinkedHashMap; // Map que respeta el orden de inserción (JSON más prolijo)
import java.util.Map;           // Estructura clave/valor que se serializa como JSON

/**
 * Manejo centralizado de errores para todos los controllers.
 * Convierte las excepciones en respuestas JSON claras con el código HTTP correcto,
 * en lugar del error 500 genérico.
 */
@RestControllerAdvice // Aplica a todos los @RestController de la app
public class ManejadorGlobalDeErrores { // Declaración de la clase

    /**
     * 404: el artículo pedido no existe.
     */
    @ExceptionHandler(ArticuloNoEncontradoException.class) // Atrapa esta excepción en cualquier controller
    public ResponseEntity<Map<String, Object>> noEncontrado(ArticuloNoEncontradoException ex) {
        return respuesta(HttpStatus.NOT_FOUND, ex.getMessage(), null); // Devolvemos 404 con el mensaje
    } // Fin de noEncontrado

    /**
     * 409: el movimiento de stock dejaría la cantidad en negativo.
     */
    @ExceptionHandler(StockInsuficienteException.class) // Atrapa esta excepción en cualquier controller
    public ResponseEntity<Map<String, Object>> stockInsuficiente(StockInsuficienteException ex) {
        return respuesta(HttpStatus.CONFLICT, ex.getMessage(), null); // Devolvemos 409 con el mensaje
    } // Fin de stockInsuficiente

    /**
     * 400: algún campo no pasó las validaciones (@NotBlank, @PositiveOrZero, etc.).
     * Devuelve un mapa campo → mensaje para que el frontend lo muestre junto a cada input.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class) // Lo lanza Spring cuando falla @Valid
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>(); // Errores por campo
        ex.getBindingResult().getFieldErrors() // Recorremos cada error de campo
                .forEach(error -> campos.putIfAbsent(error.getField(), error.getDefaultMessage())); // Uno por campo
        return respuesta(HttpStatus.BAD_REQUEST, "Hay datos inválidos", campos); // Devolvemos 400 con el detalle
    } // Fin de validacion

    /**
     * 400: un parámetro de la URL tiene un tipo incorrecto (ej.: /api/articulos/abc).
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class) // Lo lanza Spring al convertir parámetros
    public ResponseEntity<Map<String, Object>> tipoInvalido(MethodArgumentTypeMismatchException ex) {
        String mensaje = "Valor inválido para '" + ex.getName() + "': " + ex.getValue(); // Indicamos qué parámetro falló
        return respuesta(HttpStatus.BAD_REQUEST, mensaje, null); // Devolvemos 400
    } // Fin de tipoInvalido

    /**
     * 400: el cuerpo de la petición no es un JSON válido o tiene tipos incorrectos.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class) // Lo lanza Jackson al leer el body
    public ResponseEntity<Map<String, Object>> jsonInvalido(HttpMessageNotReadableException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido", null); // 400
    } // Fin de jsonInvalido

    /**
     * 400: argumentos inválidos detectados en la capa de servicio.
     */
    @ExceptionHandler(IllegalArgumentException.class) // Lo lanzamos nosotros desde el service
    public ResponseEntity<Map<String, Object>> argumentoInvalido(IllegalArgumentException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), null); // Devolvemos 400 con el mensaje
    } // Fin de argumentoInvalido

    /**
     * Arma el cuerpo JSON común a todos los errores.
     */
    private ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, String mensaje, Map<String, String> campos) {
        Map<String, Object> cuerpo = new LinkedHashMap<>(); // Cuerpo de la respuesta
        cuerpo.put("fecha", LocalDateTime.now());   // Cuándo ocurrió
        cuerpo.put("estado", estado.value());       // Código HTTP numérico
        cuerpo.put("error", estado.getReasonPhrase()); // Texto del código HTTP
        cuerpo.put("mensaje", mensaje);             // Mensaje legible
        if (campos != null) { // Solo si hubo errores de validación
            cuerpo.put("campos", campos); // Detalle por campo
        }
        return ResponseEntity.status(estado).body(cuerpo); // Construimos la respuesta
    } // Fin de respuesta
} // Fin de la clase ManejadorGlobalDeErrores
