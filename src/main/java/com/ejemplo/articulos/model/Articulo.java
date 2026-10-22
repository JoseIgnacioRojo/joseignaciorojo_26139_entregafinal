package com.ejemplo.articulos.model; // Paquete donde se encuentra la entidad Articulo

// Importamos todas las anotaciones de JPA con jakarta.persistence
import jakarta.persistence.Entity;       // Marca la clase como entidad JPA
import jakarta.persistence.Table;        // Permite personalizar el nombre de la tabla
import jakarta.persistence.Id;           // Indica el campo que será clave primaria
import jakarta.persistence.GeneratedValue; // Indica que el valor será generado automáticamente
import jakarta.persistence.GenerationType; // Tipo de estrategia de generación de la clave primaria
import jakarta.persistence.Column;       // Permite personalizar el nombre y propiedades de columnas
import jakarta.persistence.PrePersist;   // Marca un método que se ejecuta antes de insertar
import jakarta.persistence.PreUpdate;    // Marca un método que se ejecuta antes de actualizar

// Importamos las anotaciones de validación (Bean Validation)
import jakarta.validation.constraints.NotBlank;      // El texto no puede ser null ni estar vacío
import jakarta.validation.constraints.NotNull;       // El valor no puede ser null
import jakarta.validation.constraints.PositiveOrZero; // El número debe ser >= 0
import jakarta.validation.constraints.Size;          // Limita el largo de un texto

import java.time.LocalDateTime; // Fecha y hora sin zona horaria, para auditar altas y cambios

/**
 * Clase de dominio que representa a un Articulo en el sistema.
 * Esta clase se mapea a una tabla de base de datos usando JPA.
 * Las anotaciones de validación se revisan en el controller gracias a @Valid.
 */
@Entity // Indica que esta clase es una entidad persistente
@Table(name = "articulo") // Nombre de la tabla asociada en la base de datos
public class Articulo { // Declaración de la clase pública Articulo

    @Id // Indica que el campo id es la clave primaria de la entidad
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Usa autoincremental de la base de datos (IDENTITY)
    @Column(name = "id") // Nombre de la columna en la tabla (opcional, aquí solo lo explicitamos)
    private Long id; // Identificador único del articulo

    @NotBlank(message = "El nombre es obligatorio") // No se permite un nombre vacío
    @Size(max = 200, message = "El nombre no puede superar los 200 caracteres") // Coincide con el largo de la columna
    @Column(name = "nombre", nullable = false, length = 200) // Columna para el nombre, obligatorio, largo máximo 200
    private String nombre; // Nombre o descripción corta del artículo

    @Size(max = 200, message = "La descripción no puede superar los 200 caracteres") // Límite de largo
    @Column(name = "descripcion", length = 200) // Columna opcional (ya existía en la tabla como varchar(200))
    private String descripcion; // Descripción larga del artículo

    @NotNull(message = "El precio es obligatorio") // El precio tiene que venir siempre
    @PositiveOrZero(message = "El precio no puede ser negativo") // No aceptamos precios negativos
    @Column(name = "precio", nullable = false) // Columna para el precio, obligatorio
    private Double precio; // Precio del artículo

    @Size(max = 500, message = "La imagen no puede superar los 500 caracteres") // Límite de largo de la URL
    @Column(name = "imagen", nullable = true, length = 500) // Columna para la URL o ruta de la imagen (puede ser null)
    private String imagen; // URL o ruta de la imagen representativa del artículo

    @Size(max = 100, message = "La categoría no puede superar los 100 caracteres") // Límite de largo
    @Column(name = "categoria", length = 100) // Columna opcional para agrupar artículos
    private String categoria; // Categoría del artículo (ej.: "Computación", "Accesorios")

    @PositiveOrZero(message = "El stock no puede ser negativo") // No puede haber stock negativo
    @Column(name = "stock") // Columna nullable para no romper filas que ya existían antes de agregarla
    private Integer stock; // Unidades disponibles

    @Column(name = "fecha_creacion", updatable = false) // Se guarda una sola vez, al crear
    private LocalDateTime fechaCreacion; // Momento en que se dio de alta el artículo

    @Column(name = "fecha_actualizacion") // Se actualiza en cada modificación
    private LocalDateTime fechaActualizacion; // Momento de la última modificación

    /**
     * Constructor vacío requerido por JPA.
     * Es obligatorio para que el framework pueda instanciar la entidad.
     */
    public Articulo() { // Constructor por defecto sin parámetros
        // No hace nada explícitamente, pero es necesario que exista
    } // Fin del constructor vacío

    /**
     * Constructor completo para crear instancias de Articulo fácilmente en el código.
     * No es usado por JPA directamente, pero es útil para nuestra lógica de negocio.
     */
    public Articulo(Long id, String nombre, Double precio, String imagen) { // Constructor con los campos originales
        this.id = id;           // Asignamos el parámetro id al atributo id de la clase
        this.nombre = nombre;   // Asignamos el parámetro nombre al atributo nombre
        this.precio = precio;   // Asignamos el parámetro precio al atributo precio
        this.imagen = imagen;   // Asignamos el parámetro imagen al atributo imagen
    } // Fin del constructor con parámetros

    /**
     * Constructor con todos los datos de negocio (sin id ni fechas, que se generan solos).
     * Lo usamos para cargar datos de ejemplo.
     */
    public Articulo(String nombre, String descripcion, Double precio, String imagen, String categoria, Integer stock) {
        this.nombre = nombre;           // Nombre del artículo
        this.descripcion = descripcion; // Descripción larga
        this.precio = precio;           // Precio
        this.imagen = imagen;           // URL de la imagen
        this.categoria = categoria;     // Categoría
        this.stock = stock;             // Unidades disponibles
    } // Fin del constructor de negocio

    // =========================
    // Callbacks de JPA
    // =========================

    /**
     * Se ejecuta automáticamente antes del INSERT.
     * Completa las fechas y deja el stock en 0 si no vino informado.
     */
    @PrePersist // JPA llama a este método justo antes de persistir
    void alCrear() { // Método de ciclo de vida (no hace falta que sea público)
        this.fechaCreacion = LocalDateTime.now();      // Fecha de alta
        this.fechaActualizacion = this.fechaCreacion;  // Al crear, la última modificación es el alta
        if (this.stock == null) { // Si no se informó stock...
            this.stock = 0;       // ...arrancamos en cero
        }
    } // Fin de alCrear

    /**
     * Se ejecuta automáticamente antes del UPDATE.
     */
    @PreUpdate // JPA llama a este método justo antes de actualizar
    void alActualizar() { // Método de ciclo de vida
        this.fechaActualizacion = LocalDateTime.now(); // Registramos el momento del cambio
    } // Fin de alActualizar

    // =========================
    // Getters y Setters
    // =========================

    // Getter del campo id
    public Long getId() { // Devuelve el valor actual de id
        return id; // Retorna el valor almacenado en el atributo id
    } // Fin del getter de id

    // Setter del campo id
    public void setId(Long id) { // Recibe un nuevo valor para el atributo id
        this.id = id; // Asigna el valor recibido al atributo id
    } // Fin del setter de id

    // Getter del campo nombre
    public String getNombre() { // Devuelve el valor actual del atributo nombre
        return nombre; // Retorna el valor almacenado en nombre
    } // Fin del getter de nombre

    // Setter del campo nombre
    public void setNombre(String nombre) { // Recibe un nuevo valor para el atributo nombre
        this.nombre = nombre; // Asigna el valor recibido al atributo nombre
    } // Fin del setter de nombre

    // Getter del campo descripcion
    public String getDescripcion() { // Devuelve la descripción del artículo
        return descripcion; // Retorna el valor almacenado en descripcion
    } // Fin del getter de descripcion

    // Setter del campo descripcion
    public void setDescripcion(String descripcion) { // Recibe una nueva descripción
        this.descripcion = descripcion; // Asigna el valor recibido al atributo descripcion
    } // Fin del setter de descripcion

    // Getter del campo precio
    public Double getPrecio() { // Devuelve el valor actual del atributo precio
        return precio; // Retorna el valor almacenado en precio
    } // Fin del getter de precio

    // Setter del campo precio
    public void setPrecio(Double precio) { // Recibe un nuevo valor para el atributo precio
        this.precio = precio; // Asigna el valor recibido al atributo precio
    } // Fin del setter de precio

    // Getter del campo imagen
    public String getImagen() { // Devuelve el valor actual del atributo imagen
        return imagen; // Retorna la URL o ruta de la imagen del artículo
    } // Fin del getter de imagen

    // Setter del campo imagen
    public void setImagen(String imagen) { // Recibe un nuevo valor para el atributo imagen
        this.imagen = imagen; // Asigna el valor recibido al atributo imagen
    } // Fin del setter de imagen

    // Getter del campo categoria
    public String getCategoria() { // Devuelve la categoría del artículo
        return categoria; // Retorna el valor almacenado en categoria
    } // Fin del getter de categoria

    // Setter del campo categoria
    public void setCategoria(String categoria) { // Recibe una nueva categoría
        this.categoria = categoria; // Asigna el valor recibido al atributo categoria
    } // Fin del setter de categoria

    // Getter del campo stock
    public Integer getStock() { // Devuelve las unidades disponibles
        return stock; // Retorna el valor almacenado en stock
    } // Fin del getter de stock

    // Setter del campo stock
    public void setStock(Integer stock) { // Recibe una nueva cantidad de stock
        this.stock = stock; // Asigna el valor recibido al atributo stock
    } // Fin del setter de stock

    // Getter del campo fechaCreacion (no tiene setter: la maneja JPA con @PrePersist)
    public LocalDateTime getFechaCreacion() { // Devuelve la fecha de alta
        return fechaCreacion; // Retorna el valor almacenado en fechaCreacion
    } // Fin del getter de fechaCreacion

    // Getter del campo fechaActualizacion (no tiene setter: la maneja JPA con @PreUpdate)
    public LocalDateTime getFechaActualizacion() { // Devuelve la fecha de la última modificación
        return fechaActualizacion; // Retorna el valor almacenado en fechaActualizacion
    } // Fin del getter de fechaActualizacion
} // Fin de la clase Articulo
