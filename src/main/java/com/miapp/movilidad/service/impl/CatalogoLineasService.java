package com.miapp.movilidad.service.impl;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import com.miapp.movilidad.repository.gtfs.LineaPublicada;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.repository.gtfs.RedTransporteRepository;
import org.springframework.stereotype.Service;

@Service
public class CatalogoLineasService {
    private static final int POR_PAGINA = 50;
    private final RedTransporteRepository repositorio;

    public CatalogoLineasService(RedTransporteRepository repositorio) {
        this.repositorio = repositorio;
    }

    public Pagina consultar(String texto, RedGtfs red, int pagina) {
        String filtro;
        List<LineaPublicada> lineas;
        int paginas;
        int actual;
        int desde;

        filtro = texto.strip().toLowerCase(Locale.ROOT);
        lineas = repositorio.lineas().stream()
                .filter(linea -> (red == null || red == linea.red()) && coincide(linea, filtro))
                .sorted(Comparator.comparing(LineaPublicada::red).thenComparing(LineaPublicada::codigo))
                .toList();
        paginas = Math.max(1, (lineas.size() + POR_PAGINA - 1) / POR_PAGINA);
        actual = Math.max(1, Math.min(pagina, paginas));
        desde = (actual - 1) * POR_PAGINA;
        return new Pagina(lineas.subList(desde, Math.min(desde + POR_PAGINA, lineas.size())), actual, paginas, lineas.size());
    }

    private boolean coincide(LineaPublicada linea, String filtro) {
        return linea.codigo().toLowerCase(Locale.ROOT).contains(filtro)
                || linea.descripcion().toLowerCase(Locale.ROOT).contains(filtro);
    }

    public record Pagina(List<LineaPublicada> lineas, int actual, int paginas, int total) {
    }
}
