package com.miapp.movilidad.dto;

import com.miapp.movilidad.model.EjecucionMonitoreo;
import com.miapp.movilidad.model.Trayecto;

public class EstadoTrayecto {
    private Trayecto trayecto;
    private EjecucionMonitoreo ultimoMonitoreo;

    public EstadoTrayecto() {
    }

    public EstadoTrayecto(Trayecto trayecto, EjecucionMonitoreo ultimoMonitoreo) {
        this.trayecto = trayecto;
        this.ultimoMonitoreo = ultimoMonitoreo;
    }

    public Trayecto getTrayecto() {
        return trayecto;
    }

    public void setTrayecto(Trayecto trayecto) {
        this.trayecto = trayecto;
    }

    public EjecucionMonitoreo getUltimoMonitoreo() {
        return ultimoMonitoreo;
    }

    public void setUltimoMonitoreo(EjecucionMonitoreo ultimoMonitoreo) {
        this.ultimoMonitoreo = ultimoMonitoreo;
    }
}
