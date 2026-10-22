package com.ejemplo.articulos.config; // Paquete de configuración de la app

// Importamos la entidad para crear los artículos de ejemplo
import com.ejemplo.articulos.model.Articulo;
// Importamos el servicio: la carga inicial respeta las capas y no usa el repositorio directo
import com.ejemplo.articulos.service.ArticuloService;
// CommandLineRunner se ejecuta una vez, apenas termina de arrancar la app
import org.springframework.boot.CommandLineRunner;
// Anotaciones para declarar beans de configuración
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List; // Lista de artículos de ejemplo

/**
 * Carga artículos de ejemplo la primera vez que se levanta la app.
 * Solo actúa si la tabla está vacía: nunca pisa ni duplica datos existentes.
 */
@Configuration // Clase de configuración de Spring
public class DatosIniciales { // Declaración de la clase

    /**
     * Bean que Spring ejecuta automáticamente al iniciar.
     */
    @Bean // Registramos el CommandLineRunner como bean
    CommandLineRunner cargarDatosDeEjemplo(ArticuloService articuloService) { // Spring inyecta el servicio
        return args -> { // Código que se ejecuta al arrancar
            if (!articuloService.listarArticulos().isEmpty()) { // Si ya hay artículos...
                return; // ...no hacemos nada
            }
            // Artículos de ejemplo: nombre, descripción, precio, imagen, categoría, stock
            List<Articulo> ejemplos = List.of(
                    new Articulo("Notebook 15\" Ryzen 7", "16 GB de RAM, SSD de 512 GB, pantalla Full HD.", 1250000.0, null, "Computación", 8),
                    new Articulo("Monitor 27\" 4K", "Panel IPS, 60 Hz, entradas HDMI y DisplayPort.", 480000.0, null, "Computación", 3),
                    new Articulo("Mouse inalámbrico", "Sensor óptico de 1600 DPI, receptor USB.", 18500.0, null, "Accesorios", 25),
                    new Articulo("Teclado mecánico", "Switches rojos, retroiluminación RGB, layout español.", 95000.0, null, "Accesorios", 0),
                    new Articulo("Auriculares Bluetooth", "Cancelación de ruido activa, 30 h de batería.", 135000.0, null, "Audio", 12),
                    new Articulo("Parlante portátil", "Resistente al agua IPX7, 20 W.", 72000.0, null, "Audio", 4),
                    new Articulo("Disco SSD 1 TB", "NVMe PCIe 4.0, lectura de hasta 5000 MB/s.", 110000.0, null, "Almacenamiento", 15),
                    new Articulo("Pendrive 128 GB", "USB 3.2, carcasa metálica.", 14000.0, null, "Almacenamiento", 40)
            );
            ejemplos.forEach(articuloService::guardarArticulo); // Guardamos cada uno usando el servicio
        }; // Fin del CommandLineRunner
    } // Fin de cargarDatosDeEjemplo
} // Fin de la clase DatosIniciales
