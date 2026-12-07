package com.miapp.movilidad.service.impl;

import java.time.DayOfWeek;
import java.time.LocalDate;
import com.miapp.movilidad.dto.CalendarioDTO;
import com.miapp.movilidad.repository.CalendarioApiRepository;
import com.miapp.movilidad.service.CalendarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class CalendarioServiceImpl implements CalendarioService {
    private static final Logger LOG = LoggerFactory.getLogger(CalendarioServiceImpl.class);
    private final CalendarioApiRepository repositorio;

    public CalendarioServiceImpl(CalendarioApiRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public Boolean consultar(LocalDate fecha) {
        CalendarioDTO[] festivos;
        Boolean noLectivo;

        noLectivo = null;
        if (fecha.getDayOfWeek() == DayOfWeek.SATURDAY || fecha.getDayOfWeek() == DayOfWeek.SUNDAY) {
            noLectivo = true;
        } else {
            try {
                festivos = repositorio.consultar(fecha.getYear());
                if (festivos != null) {
                    noLectivo = esFestivoEnMadrid(fecha, festivos);
                }
            } catch (RestClientException excepcion) {
                LOG.warn("Nager.Date no pudo devolver los festivos ({}).", excepcion.getClass().getSimpleName());
            }
        }
        return noLectivo;
    }

    private boolean esFestivoEnMadrid(LocalDate fecha, CalendarioDTO[] festivos) {
        int indice;
        boolean encontrado;
        CalendarioDTO festivo;

        indice = 0;
        encontrado = false;
        while (indice < festivos.length && !encontrado) {
            festivo = festivos[indice];
            encontrado = fecha.equals(festivo.getDate()) && (festivo.isGlobal()
                    || (festivo.getCounties() != null && festivo.getCounties().contains("ES-MD")));
            indice++;
        }
        return encontrado;
    }
}
