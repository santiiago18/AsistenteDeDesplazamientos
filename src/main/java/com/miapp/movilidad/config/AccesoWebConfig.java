package com.miapp.movilidad.config;

import com.miapp.movilidad.security.AccesoDatosInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class AccesoWebConfig implements WebMvcConfigurer {
    private final AccesoDatosInterceptor acceso;
    public AccesoWebConfig(AccesoDatosInterceptor acceso) { this.acceso = acceso; }
    @Override
    public void addInterceptors(InterceptorRegistry registro) { registro.addInterceptor(acceso); }
}
