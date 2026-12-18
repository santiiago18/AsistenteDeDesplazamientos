package com.miapp.movilidad.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="aviso_telegram",uniqueConstraints=@UniqueConstraint(name="uk_aviso_telegram_cita_tipo",columnNames={"cita_id","horas_antes"}),indexes=@Index(name="idx_aviso_telegram_pendiente",columnList="enviado,programado"))
public class AvisoTelegram {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(optional=false,fetch=FetchType.LAZY) @JoinColumn(name="cita_id",nullable=false) private CitaMovilidad cita;
 @Column(name="horas_antes",nullable=false) private int horasAntes;
 @Column(nullable=false) private LocalDateTime programado;
 @Column(nullable=false) private boolean enviado;
 protected AvisoTelegram(){}
 public AvisoTelegram(CitaMovilidad cita,int horasAntes,LocalDateTime programado){this.cita=cita;this.horasAntes=horasAntes;this.programado=programado;}
 public Long getId(){return id;} public CitaMovilidad getCita(){return cita;} public int getHorasAntes(){return horasAntes;} public LocalDateTime getProgramado(){return programado;} public boolean isEnviado(){return enviado;} public void marcarEnviado(){enviado=true;}
}
