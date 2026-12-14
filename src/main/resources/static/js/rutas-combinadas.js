document.addEventListener("DOMContentLoaded", () => {
    for (const formulario of document.querySelectorAll("form[data-lugares]")) {
        const campos = new Map();
        for (const nombre of ["origen", "destino"]) {
            if (formulario.elements[nombre]) campos.set(nombre, configurarUbicacion(formulario, nombre));
        }
        if (formulario.id === "busqueda-ruta") prepararMapa(campos);
    }
    prepararActualizacion();
});

function configurarUbicacion(formulario, nombre) {
    const texto = formulario.elements[nombre];
    const latitud = formulario.elements[nombre + "Lat"];
    const longitud = formulario.elements[nombre + "Lon"];
    const lista = document.getElementById(nombre + "-paradas");
    let ubicaciones = [];
    let elegida = latitud.value && longitud.value ? texto.value : "";
    let espera;
    let solicitud;

    function seleccionar(nombreParada, lat, lon) {
        texto.value = nombreParada;
        elegida = nombreParada;
        latitud.value = lat;
        longitud.value = lon;
        texto.setCustomValidity("");
        texto.dispatchEvent(new Event("ubicacion"));
    }

    async function sugerir(consulta) {
        solicitud?.abort();
        solicitud = new AbortController();
        const url = new URL(formulario.dataset.lugares, window.location.origin);
        url.searchParams.set("q", consulta);
        try {
            const respuesta = await fetch(url, {signal: solicitud.signal});
            if (!respuesta.ok) return;
            const paradas = await respuesta.json();
            if (texto.value.trim() !== consulta || texto.value === elegida) return;
            ubicaciones = paradas;
            lista.replaceChildren(...paradas.map(parada => new Option(parada.nombre)));
        } catch (error) {
            if (error.name !== "AbortError") lista.replaceChildren();
        }
    }

    texto.addEventListener("input", () => {
        clearTimeout(espera);
        const punto = ubicaciones.find(parada => parada.nombre === texto.value);
        if (punto) {
            seleccionar(punto.nombre, punto.latitud, punto.longitud);
        } else if (elegida !== texto.value) {
            latitud.value = "";
            longitud.value = "";
            texto.setCustomValidity("");
            const consulta = texto.value.trim();
            if (consulta.length >= 2) {
                espera = setTimeout(() => sugerir(consulta), 240);
            } else {
                lista.replaceChildren();
            }
        }
    });

    formulario.addEventListener("submit", evento => {
        if (!latitud.value || !longitud.value) {
            evento.preventDefault();
            texto.setCustomValidity("Selecciona una de las coincidencias que aparecen al escribir.");
            texto.reportValidity();
        }
    });
    if (!elegida && texto.value.trim().length >= 2) {
        sugerir(texto.value.trim());
    }
    return {texto, latitud, longitud, seleccionar};
}

function prepararMapa(campos) {
    const selector = document.querySelector("#selector-ubicacion");
    const botones = selector.querySelectorAll("button[data-punto]");
    const marcas = new Map();
    let mapa;
    let activo = "origen";

    if (typeof L === "undefined") return;
    selector.hidden = false;
    for (const boton of botones) {
        boton.addEventListener("click", () => {
            activo = boton.dataset.punto;
            for (const opcion of botones) {
                opcion.setAttribute("aria-pressed", String(opcion === boton));
            }
        });
    }
    selector.addEventListener("toggle", () => {
        if (!selector.open) return;
        if (!mapa) {
            mapa = L.map("mapa-busqueda").setView([40.4168, -3.7038], 12);
            L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
                attribution: "&copy; OpenStreetMap contributors",
                maxZoom: 19
            }).addTo(mapa);
            mapa.on("click", evento => {
                const campo = campos.get(activo);
                const lat = evento.latlng.lat.toFixed(5);
                const lon = evento.latlng.lng.toFixed(5);
                campo.seleccionar(`Punto en el mapa (${lat}, ${lon})`, lat, lon);
            });
            for (const [nombre, campo] of campos) {
                colocarMarca(mapa, marcas, nombre, campo);
                campo.texto.addEventListener("ubicacion", () => colocarMarca(mapa, marcas, nombre, campo));
            }
            if (marcas.size > 0) mapa.fitBounds(L.featureGroup([...marcas.values()]).getBounds(), {maxZoom: 15});
        }
        mapa.invalidateSize();
    });
}

function colocarMarca(mapa, marcas, nombre, campo) {
    if (!campo.latitud.value || !campo.longitud.value) return;
    const posicion = [Number(campo.latitud.value), Number(campo.longitud.value)];
    if (marcas.has(nombre)) {
        marcas.get(nombre).setLatLng(posicion);
    } else {
        const titulo = nombre === "origen" ? "Origen" : "Destino";
        marcas.set(nombre, L.marker(posicion, {title: titulo, alt: titulo}).addTo(mapa).bindTooltip(titulo));
    }
}

function prepararActualizacion() {
    let resultado = document.querySelector("#resultado-ruta");
    let restantes = 180;
    let fallos = 0;
    let temporizador;

    async function actualizar() {
        if (document.visibilityState === "visible") {
            try {
                const respuesta = await fetch(window.location.href, {cache: "no-store", signal: AbortSignal.timeout(25000)});
                if (!respuesta.ok) throw new Error("El plan no está disponible.");
                const pagina = new DOMParser().parseFromString(await respuesta.text(), "text/html");
                const siguiente = pagina.querySelector("#resultado-ruta");
                if (siguiente && !resultado.contains(document.activeElement)) {
                    resultado.replaceWith(siguiente);
                    resultado = siguiente;
                }
                fallos = 0;
            } catch {
                fallos++;
            }
        }
        restantes--;
        programar();
    }

    function programar() {
        if (resultado?.dataset.directo === "true" && restantes > 0 && fallos < 3) {
            temporizador = setTimeout(actualizar, 60000);
        }
    }

    window.addEventListener("pagehide", () => clearTimeout(temporizador));
    window.addEventListener("pageshow", evento => {
        if (evento.persisted) programar();
    });
    programar();
}
