document.addEventListener("DOMContentLoaded", () => {
    for (const formulario of document.querySelectorAll("form[data-lugares]")) {
        const campos = new Map();
        for (const nombre of ["origen", "destino"]) {
            if (formulario.elements[nombre]) campos.set(nombre, configurarUbicacion(formulario, nombre));
        }
        if (formulario.id === "busqueda-ruta") {
            prepararOrigenActual(formulario, campos.get("origen"));
            prepararMapaBusqueda(formulario, campos);
        }
    }
    prepararResultado(document.querySelector("#resultado-ruta"));
    prepararActualizacion();
});

function configurarUbicacion(formulario, nombre) {
    const texto = formulario.elements[nombre] || formulario.elements[nombre + "Nombre"];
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
            if (consulta.length >= 2) espera = setTimeout(() => sugerir(consulta), 240);
            else lista.replaceChildren();
        }
    });

    formulario.addEventListener("submit", evento => {
        if (!latitud.value || !longitud.value) {
            evento.preventDefault();
            texto.setCustomValidity("Selecciona una coincidencia o marca el punto en el mapa.");
            texto.reportValidity();
        }
    });
    if (!elegida && texto.value.trim().length >= 2) sugerir(texto.value.trim());
    return {texto, latitud, longitud, seleccionar};
}

function prepararMapaBusqueda(formulario, campos) {
    const selector = document.querySelector("#selector-ubicacion");
    const botones = selector.querySelectorAll("button[data-punto]");
    const marcas = new Map();
    let mapa;
    let activo = "origen";

    formulario.querySelector("#intercambiar-puntos")?.addEventListener("click", () => {
        const origen = campos.get("origen");
        const destino = campos.get("destino");
        const copia = [origen.texto.value, origen.latitud.value, origen.longitud.value];
        origen.seleccionar(destino.texto.value, destino.latitud.value, destino.longitud.value);
        destino.seleccionar(copia[0], copia[1], copia[2]);
    });
    if (typeof L === "undefined") return;
    selector.hidden = false;
    for (const boton of botones) {
        boton.addEventListener("click", () => {
            activo = boton.dataset.punto;
            botones.forEach(opcion => opcion.setAttribute("aria-pressed", String(opcion === boton)));
        });
    }
    selector.addEventListener("toggle", () => {
        if (!selector.open) return;
        if (!mapa) {
            mapa = L.map("mapa-busqueda", {scrollWheelZoom: false}).setView([40.4168, -3.7038], 12);
            agregarCapaBase(mapa);
            mapa.addControl(L.control.scale({imperial: false, position: "bottomleft"}));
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
            if (marcas.size > 0) mapa.fitBounds(L.featureGroup([...marcas.values()]).getBounds().pad(.18), {maxZoom: 15});
        }
        setTimeout(() => mapa.invalidateSize(), 80);
    });
}

function agregarCapaBase(mapa) {
    prepararMapaComodo(mapa);
    const calles = L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
        maxZoom: 19,
        maxNativeZoom: 19
    });
    const humanitario = L.tileLayer("https://{s}.tile.openstreetmap.fr/hot/{z}/{x}/{y}.png", {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> · estilo HOT',
        maxZoom: 19,
        subdomains: "abc"
    });
    calles.addTo(mapa);
    L.control.layers({"Calles": calles, "Humanitario": humanitario}, null, {position: "topright", collapsed: true})
        .addTo(mapa);
}

function iconoMarcador(texto, tipo = "parada") {
    return L.divIcon({
        className: `mapa-marcador mapa-marcador-${tipo}`,
        html: `<span>${texto}</span>`,
        iconSize: [34, 34],
        iconAnchor: [17, 17]
    });
}

function colocarMarca(mapa, marcas, nombre, campo) {
    if (!campo.latitud.value || !campo.longitud.value) {
        if (marcas.has(nombre)) {
            mapa.removeLayer(marcas.get(nombre));
            marcas.delete(nombre);
        }
        return;
    }
    const posicion = [Number(campo.latitud.value), Number(campo.longitud.value)];
    const titulo = nombre === "origen" ? "Origen" : "Destino";
    if (marcas.has(nombre)) {
        marcas.get(nombre).setLatLng(posicion).bindPopup(escaparHtml(campo.texto.value));
    } else {
        marcas.set(nombre, L.marker(posicion, {icon: iconoMarcador(nombre === "origen" ? "A" : "B", nombre)})
            .addTo(mapa).bindPopup(escaparHtml(campo.texto.value)).bindTooltip(titulo));
    }
    if (marcas.size > 1) mapa.fitBounds(L.featureGroup([...marcas.values()]).getBounds().pad(.18), {maxZoom: 15});
}

function prepararResultado(resultado) {
    if (!resultado) return;
    const contenedor = resultado.querySelector("#opciones-ruta");
    const tarjetas = [...(contenedor?.querySelectorAll(".ruta-opcion") ?? [])];
    const botonesOrden = resultado.querySelectorAll("[data-ordenar]");
    let mapa;
    let capa;

    function dibujarMapa(indice) {
        const datos = resultado.querySelector(`[data-mapa-opcion][data-opcion="${indice}"]`);
        if (!datos || typeof L === "undefined") return;
        const segmentos = [...datos.querySelectorAll("[data-segmento-mapa]")];
        const puntosTodos = [];
        capa.clearLayers();
        segmentos.forEach((segmento, indiceSegmento) => {
            const puntos = [...segmento.querySelectorAll("[data-punto-mapa]")].map(punto => ({
                nombre: punto.dataset.nombre,
                lat: Number(punto.dataset.lat),
                lon: Number(punto.dataset.lon)
            })).filter(punto => Number.isFinite(punto.lat) && Number.isFinite(punto.lon));
            if (!puntos.length) return;
            puntosTodos.push(...puntos);
            const coordenadas = puntos.map(punto => [punto.lat, punto.lon]);
            const esPie = segmento.dataset.tipo === "pie";
            const color = esPie ? "#ee9a2c" : colorTransporte(segmento.dataset.linea, segmento.dataset.red);
            if (coordenadas.length > 1) {
                if (!esPie) L.polyline(coordenadas, {color: "#fff", weight: 10, opacity: .95,
                    lineCap: "round", lineJoin: "round"}).addTo(capa);
                L.polyline(coordenadas, {color, weight: esPie ? 5 : 6, opacity: .9,
                    dashArray: esPie ? "7 9" : null, lineCap: "round", lineJoin: "round"}).addTo(capa);
            }
            puntos.forEach((punto, indicePunto) => {
                const inicio = indiceSegmento === 0 && indicePunto === 0;
                const fin = indiceSegmento === segmentos.length - 1 && indicePunto === puntos.length - 1;
                if (inicio || fin) {
                    L.marker([punto.lat, punto.lon], {icon: iconoMarcador(inicio ? "A" : "B", inicio ? "origen" : "destino")})
                        .bindPopup(`<strong>${inicio ? "Salida" : "Llegada"}</strong><br>${escaparHtml(punto.nombre)}`).addTo(capa);
                } else if (indicePunto === 0 || indicePunto === puntos.length - 1) {
                    L.circleMarker([punto.lat, punto.lon], {radius: 5, color: "#fff", weight: 2, fillColor: color, fillOpacity: 1})
                        .bindTooltip(escaparHtml(punto.nombre), {direction: "top"}).addTo(capa);
                }
            });
        });
        if (puntosTodos.length) {
            const limites = L.latLngBounds(puntosTodos.map(punto => [punto.lat, punto.lon]));
            mapa.fitBounds(limites.pad(.2), {maxZoom: 14, animate: true});
        }
    }

    function seleccionar(tarjeta) {
        if (!tarjeta) return;
        tarjetas.forEach(opcion => {
            const activa = opcion === tarjeta;
            opcion.classList.toggle("seleccionada", activa);
            opcion.querySelector("[data-seleccionar-opcion]")?.setAttribute("aria-expanded", String(activa));
            const detalle = opcion.querySelector("details");
            if (detalle) detalle.open = activa;
        });
        dibujarMapa(tarjeta.dataset.identificador);
    }

    function ordenar(criterio) {
        const valor = tarjeta => Number(tarjeta.dataset[criterio]);
        tarjetas.sort((a, b) => {
            const principal = valor(a) - valor(b);
            if (principal !== 0) return principal;
            return Number(a.dataset.minutos) - Number(b.dataset.minutos);
        });
        tarjetas.forEach((tarjeta, indice) => {
            tarjeta.dataset.opcion = String(indice);
            tarjeta.querySelector(".ruta-opcion-numero").textContent = String(indice + 1);
            tarjeta.querySelector(".ruta-opcion-titulo").textContent = indice === 0 ? "Mejor para este filtro" : `Ruta ${indice + 1}`;
            contenedor.append(tarjeta);
        });
        seleccionar(tarjetas[0]);
    }

    botonesOrden.forEach(boton => boton.addEventListener("click", () => {
        botonesOrden.forEach(opcion => {
            const activa = opcion === boton;
            opcion.classList.toggle("active", activa);
            opcion.setAttribute("aria-pressed", String(activa));
        });
        const criterio = boton.dataset.ordenar === "transbordos" ? "transbordos"
            : boton.dataset.ordenar === "caminar" ? "caminata" : "minutos";
        ordenar(criterio);
    }));
    tarjetas.forEach(tarjeta => tarjeta.querySelector("[data-seleccionar-opcion]")
        ?.addEventListener("click", () => seleccionar(tarjeta)));

    colorearEtapas(resultado);
    if (tarjetas.length && typeof L !== "undefined") {
        mapa = L.map("mapa-itinerario", {scrollWheelZoom: false, zoomControl: true}).setView([40.4168, -3.7038], 12);
        agregarCapaBase(mapa);
        mapa.addControl(L.control.scale({imperial: false, position: "bottomleft"}));
        capa = L.layerGroup().addTo(mapa);
        resultado._mapaLeaflet = mapa;
        seleccionar(tarjetas[0]);
        setTimeout(() => mapa.invalidateSize(), 100);
    }
}

function colorTransporte(linea = "", red = "") {
    const categoria = red.toLowerCase();
    const texto = linea.toUpperCase();
    const identificador = texto.match(/(?:COGE|ORIENTATIVO\s*·)\s*(ML\s*\d+|L\s*\d+|R|\d+)/)?.[1]?.replace(/\s/g, "");
    const coloresMetro = {
        "1": "#3cb4e6", "2": "#e1251a", "3": "#ffcd00", "4": "#a65a29",
        "5": "#80bd00", "6": "#7b868c", "7": "#ff8202", "8": "#ee6fbc",
        "9": "#b11cab", "10": "#003da7", "11": "#00953b", "12": "#a19300", "R": "#003da7",
        "ML1": "#3cb4e6", "ML2": "#8c5a9e", "ML3": "#e1251a"
    };
    if (categoria.includes("metro") && identificador && coloresMetro[identificador]) return coloresMetro[identificador];
    if (categoria.includes("cercan")) return "#8d2635";
    if (categoria.includes("emt") || categoria.includes("urbano")) return "#e56a32";
    if (categoria.includes("interurbano")) return "#1c73a8";
    return "#335f9e";
}

function colorearEtapas(resultado) {
    resultado.querySelectorAll(".ruta-pasos li").forEach(etapa => {
        const color = etapa.classList.contains("paso-caminar")
            ? "#ee9a2c" : colorTransporte(etapa.dataset.linea, etapa.dataset.red);
        etapa.style.setProperty("--color-etapa", color);
        const icono = etapa.querySelector(".ruta-paso-icono");
        if (icono && etapa.classList.contains("paso-transporte")) icono.style.backgroundColor = color;
    });
}

function escaparHtml(texto = "") {
    return texto.replace(/[&<>"']/g, caracter => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", "\"": "&quot;", "'": "&#39;"}[caracter]));
}

function prepararActualizacion() {
    let resultado = document.querySelector("#resultado-ruta");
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
                    resultado._mapaLeaflet?.remove();
                    resultado.replaceWith(siguiente);
                    resultado = siguiente;
                    prepararResultado(resultado);
                }
                fallos = 0;
            } catch {
                fallos++;
            }
        }
        programar();
    }

    function programar() {
        if (resultado?.dataset.directo === "true" && fallos < 3) temporizador = setTimeout(actualizar, 60000);
    }

    window.addEventListener("pagehide", () => clearTimeout(temporizador));
    window.addEventListener("pageshow", evento => {
        if (evento.persisted) programar();
    });
    programar();
}

function prepararOrigenActual(formulario, origen) {
    const boton = formulario.querySelector('#origen-ubicacion-actual');
    const estado = formulario.querySelector('#estado-origen-actual');
    if (!boton || !origen) return;
    let revision = 0;
    const informar = texto => {estado.hidden = false;estado.textContent = texto;};
    const cambiado = () => {revision++;estado.hidden = true;};
    origen.texto.addEventListener('input', cambiado);
    origen.texto.addEventListener('ubicacion', cambiado);
    boton.addEventListener('click', () => {
        if (!navigator.geolocation) {informar('Ubicación no disponible en este navegador. Escribe una dirección o elige en el mapa.');return;}
        const turno = ++revision;
        boton.disabled = true;
        informar('Buscando tu ubicación…');
        navigator.geolocation.getCurrentPosition(posicion => {
            boton.disabled = false;
            if (turno !== revision) return;
            origen.seleccionar('Mi ubicación actual', posicion.coords.latitude.toFixed(6), posicion.coords.longitude.toFixed(6));
            informar('Origen actualizado · precisión aproximada: ' + Math.round(posicion.coords.accuracy) + ' m.');
            if (!formulario.elements.destino.value) formulario.elements.destino.focus();
        }, error => {
            boton.disabled = false;
            if (turno !== revision) return;
            informar(error.code === 1 ? 'Permiso de ubicación denegado. Puedes escribir una dirección o elegir en el mapa.' : 'No se pudo obtener tu ubicación. Inténtalo otra vez o escribe una dirección.');
        }, {enableHighAccuracy:true, timeout:12000, maximumAge:0});
    });
}
