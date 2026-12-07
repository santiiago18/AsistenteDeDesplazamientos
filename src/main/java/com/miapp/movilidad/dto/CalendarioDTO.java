package com.miapp.movilidad.dto;

import java.time.LocalDate;
import java.util.List;

public class CalendarioDTO {
    private LocalDate date;
    private boolean global;
    private List<String> counties;

    public CalendarioDTO() {
    }

    public CalendarioDTO(LocalDate date, boolean global, List<String> counties) {
        this.date = date;
        this.global = global;
        this.counties = counties;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public boolean isGlobal() {
        return global;
    }

    public void setGlobal(boolean global) {
        this.global = global;
    }

    public List<String> getCounties() {
        return counties;
    }

    public void setCounties(List<String> counties) {
        this.counties = counties;
    }
}
