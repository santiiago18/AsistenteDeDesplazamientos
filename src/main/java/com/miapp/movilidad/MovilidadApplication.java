package com.miapp.movilidad;

import com.miapp.movilidad.config.DatosIniciales;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MovilidadApplication {
    public static void main(String[] args) {
        SpringApplication.run(MovilidadApplication.class, args);
    }

    @Bean
    public CommandLineRunner iniciarDatos(DatosIniciales datosIniciales) {
        return argumentos -> datosIniciales.cargar();
    }

    
}
