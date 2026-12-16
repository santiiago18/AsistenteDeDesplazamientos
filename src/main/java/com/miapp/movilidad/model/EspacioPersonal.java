package com.miapp.movilidad.model;
import jakarta.persistence.*;
@Entity
public class EspacioPersonal {
    @Id private Long id;
    @Lob @Column(columnDefinition="LONGTEXT") private String contenido;
    protected EspacioPersonal() {}
    public EspacioPersonal(Long id, String contenido) { this.id=id; this.contenido=contenido; }
    public String getContenido() { return contenido; }
}
