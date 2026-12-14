package com.miapp.movilidad.repository.gtfs;

public enum RedGtfs {
    INTERURBANO("interurbano", "Interurbanos CRTM", "885399f83408473c8d815e40c5e702b7"),
    EMT("emt", "EMT Madrid · CRTM", "868df0e58fca47e79b942902dffd7da0"),
    URBANO("urbano", "Autobuses urbanos municipales · CRTM", "357e63c2904f43aeb5d8a267a64346d8"),
    METRO("metro", "Metro de Madrid · CRTM", "5c7f2951962540d69ffe8f640d94c246"),
    LIGERO("ligero", "Metro Ligero · CRTM", "aaed26cc0ff64b0c947ac0bc3e033196"),
    CERCANIAS("cercanias", "Renfe Cercanías · CRTM", "1a25440bf66f499bae2657ec7fb40144");

    private final String archivo;
    private final String etiqueta;
    private final String elemento;

    RedGtfs(String archivo, String etiqueta, String elemento) {
        this.archivo = archivo;
        this.etiqueta = etiqueta;
        this.elemento = elemento;
    }

    public String getArchivo() {
        return archivo;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public String getDescarga() {
        return "https://www.arcgis.com/sharing/rest/content/items/" + elemento + "/data";
    }

    public String getFicha() {
        return "https://crtm.maps.arcgis.com/home/item.html?id=" + elemento;
    }
}
