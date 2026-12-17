"use strict";

function leerPuntos(id) {
    const lista = document.querySelectorAll("[data-ruta]");
    const ruta = Array.from(lista).find(elemento => elemento.dataset.ruta === id);
    if (!ruta) {
        return [];
    }
    return Array.from(ruta.children).map(elemento => ({
        lat: Number(elemento.dataset.lat),
        lon: Number(elemento.dataset.lon),
        nombre: elemento.textContent
    })).filter(punto => Number.isFinite(punto.lat) && Number.isFinite(punto.lon));
}

function dibujarEsquema(contenedor, puntos) {
    const lienzo = document.createElement("canvas");
    lienzo.width = 700;
    lienzo.height = 300;
    lienzo.setAttribute("aria-label", "Esquema del recorrido con paradas numeradas");
    const contexto = lienzo.getContext("2d");
    const latitudes = puntos.map(punto => punto.lat);
    const longitudes = puntos.map(punto => punto.lon);
    const sur = Math.min(...latitudes);
    const oeste = Math.min(...longitudes);
    const amplitudLat = Math.max(...latitudes) - sur || 1;
    const amplitudLon = Math.max(...longitudes) - oeste || 1;
    const coordenadas = puntos.map(punto => [
        55 + (punto.lon - oeste) * 590 / amplitudLon,
        245 - (punto.lat - sur) * 190 / amplitudLat
    ]);

    contexto.fillStyle = "#edf4ef";
    contexto.fillRect(0, 0, lienzo.width, lienzo.height);
    contexto.strokeStyle = "#176653";
    contexto.lineWidth = 5;
    contexto.setLineDash([12, 8]);
    contexto.beginPath();
    coordenadas.forEach(([x, y], indice) => {
        if (indice === 0) {
            contexto.moveTo(x, y);
        } else {
            contexto.lineTo(x, y);
        }
    });
    contexto.stroke();
    contexto.setLineDash([]);
    contexto.font = "bold 16px system-ui";
    contexto.textAlign = "center";
    contexto.textBaseline = "middle";
    coordenadas.forEach(([x, y], indice) => {
        contexto.fillStyle = "#176653";
        contexto.beginPath();
        contexto.arc(x, y, 15, 0, Math.PI * 2);
        contexto.fill();
        contexto.fillStyle = "white";
        contexto.fillText(String(indice + 1), x, y);
    });
    const lista = document.createElement("ol");
    lista.className = "plan-leyenda";
    puntos.forEach(punto => {
        const elemento = document.createElement("li");
        elemento.textContent = punto.nombre;
        lista.append(elemento);
    });
    contenedor.replaceChildren(lienzo, lista);
}

function iniciarMapa() {
    const contenedor = document.getElementById("mapa-trayecto");
    const estado = document.getElementById("estado-mapa");
    const selector = document.getElementById("ruta-mapa");
    const leaflet = window.L;
    let mapa = null;
    let recorrido = null;
    let baseCartografica = true;

    function mostrarRuta() {
        const puntos = leerPuntos(selector.value);
        if (puntos.length === 0) {
            return;
        }
        if (!leaflet || !baseCartografica) {
            estado.textContent = "Mapa base no disponible. Se muestra el esquema del recorrido.";
            estado.hidden = false;
            dibujarEsquema(contenedor, puntos);
            return;
        }
        if (!mapa) {
            mapa = leaflet.map(contenedor, { scrollWheelZoom: false });
            prepararMapaComodo(mapa);
            const teselas = leaflet.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
                maxZoom: 19,
                attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
            });
            teselas.once("tileerror", () => {
                baseCartografica = false;
                setTimeout(() => {
                    mapa.remove();
                    mapa = null;
                    mostrarRuta();
                }, 0);
            });
            teselas.addTo(mapa);
        }
        if (recorrido) {
            recorrido.remove();
        }
        recorrido = leaflet.layerGroup().addTo(mapa);
        const linea = puntos.map(punto => [punto.lat, punto.lon]);
        leaflet.polyline(linea, { color: "#176653", weight: 5, dashArray: "10 7" }).addTo(recorrido);
        puntos.forEach(punto => {
            const etiqueta = document.createElement("span");
            etiqueta.textContent = punto.nombre;
            leaflet.marker([punto.lat, punto.lon]).bindPopup(etiqueta).addTo(recorrido);
        });
        mapa.fitBounds(linea, { padding: [25, 25], maxZoom: 15 });
    }

    if (contenedor && selector && estado) {
        selector.addEventListener("change", mostrarRuta);
        mostrarRuta();
    }
}

function iniciarCuentaAtras() {
    const elemento = document.getElementById("cuenta-atras");
    if (!elemento) {
        return;
    }
    const vence = Number(elemento.dataset.vencimiento);
    const seMostroConMargen = vence > Date.now();
    if (!Number.isFinite(vence)) {
        return;
    }

    function actualizar() {
        const restante = vence - Date.now();
        if (restante > 0) {
            const minutos = Math.ceil(restante / 60000);
            elemento.textContent = minutos === 1 ? "Queda 1 min para salir." : "Quedan " + minutos + " min para salir.";
            setTimeout(actualizar, Math.min(15000, restante + 100));
        } else if (seMostroConMargen) {
            window.location.reload();
        } else {
            elemento.textContent = "Se agotó el margen. Pulsa Recalcular para ver las alternativas.";
        }
    }

    actualizar();
}

iniciarMapa();
iniciarCuentaAtras();
