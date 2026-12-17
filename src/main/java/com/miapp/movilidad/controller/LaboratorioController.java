package com.miapp.movilidad.controller;
import com.fasterxml.jackson.databind.*;
import com.miapp.movilidad.model.EspacioPersonal;
import com.miapp.movilidad.repository.*;
import com.miapp.movilidad.repository.gtfs.RepositorioGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;
import com.miapp.movilidad.security.UsuarioActual;
import com.miapp.movilidad.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
@Controller
public class LaboratorioController {
    private final UsuarioActual actual; private final EspacioPersonalRepository espacios;
    private final TrayectoRepository trayectos; private final ObjectMapper json; private final UsuarioService usuarios;
    private final RepositorioGtfs gtfs;
    public LaboratorioController(UsuarioActual actual, EspacioPersonalRepository espacios, TrayectoRepository trayectos, ObjectMapper json, UsuarioService usuarios, RepositorioGtfs gtfs) {
        this.actual=actual;this.espacios=espacios;this.trayectos=trayectos;this.json=json;this.usuarios=usuarios;
        this.gtfs=gtfs;
    }
    @GetMapping("/laboratorio") public String laboratorio() {return "laboratorio";}
    @GetMapping("/api/personal") @ResponseBody
    public JsonNode leer() throws Exception {return json.readTree(espacios.findById(actual.id()).map(EspacioPersonal::getContenido).orElse("{}"));}
    @PostMapping("/api/personal") @ResponseBody
    public void guardar(@RequestBody JsonNode datos) {
        String texto=datos.toString();
        if(!datos.isObject() || texto.length()>150000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        espacios.save(new EspacioPersonal(actual.id(),texto));
    }
    @GetMapping("/api/personal/trayectos") @ResponseBody
    public java.util.List<java.util.Map<String,Object>> trayectos() {
        return trayectos.findByUsuarioIdOrderByNombreAsc(actual.id()).stream().map(t -> java.util.Map.<String,Object>of("id",t.getId(),"nombre",t.getNombre(),"minutos",t.getMinutosBase(),"objetivo",t.getHoraObjetivo().toString())).toList();
    }
    @PostMapping("/api/personal/eliminar") @ResponseBody @Transactional
    public void eliminar(@RequestBody JsonNode confirmacion, HttpServletRequest peticion) throws Exception {
        if(!"ELIMINAR".equals(confirmacion.path("confirmacion").asText())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Long id=actual.id(); espacios.deleteById(id); usuarios.eliminar(id); peticion.logout();
        var sesion=peticion.getSession(false); if(sesion!=null) sesion.invalidate();
    }
    @GetMapping("/api/personal/{seccion}") @ResponseBody
    public JsonNode seccion(@PathVariable String seccion) throws Exception {
        String clave=switch(seccion) {
            case "proximo-viaje", "ruta-recomendada" -> "ultimoEscenario";
            case "historial" -> "diario";
            case "preferencias" -> "preferencias";
            case "incidencias" -> "eventos";
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        };
        return leer().path(clave);
    }
    @GetMapping("/api/personal/sistema") @ResponseBody
    public java.util.List<java.util.Map<String,Object>> sistema() {
        actual.id();
        return java.util.Arrays.stream(RedGtfs.values()).map(red -> {
            var archivo=gtfs.archivo(red);
            try {
                if(java.nio.file.Files.isRegularFile(archivo)) return java.util.Map.<String,Object>of(
                        "red", red.getEtiqueta(), "estado", "Archivo disponible",
                        "modificado", java.nio.file.Files.getLastModifiedTime(archivo).toInstant().toString(),
                        "bytes", java.nio.file.Files.size(archivo));
                return java.util.Map.<String,Object>of("red",red.getEtiqueta(),"estado","Sin archivo local");
            } catch(java.io.IOException e) {
                return java.util.Map.<String,Object>of("red",red.getEtiqueta(),"estado","No se pudo consultar");
            }
        }).toList();
    }
}
