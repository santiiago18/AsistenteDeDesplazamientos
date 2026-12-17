document.addEventListener('DOMContentLoaded', () => {
    const form = document.querySelector('#trayecto-ubicaciones');
    if (!form) return;
    const lugar=new URLSearchParams(location.search).get("lugar");if(["Casa","Trabajo"].includes(lugar)&&!form.elements.nombre.value)form.elements.nombre.value=lugar;
    const estado = document.querySelector('#estado-ubicaciones');
    const campos = new Map(['origen', 'destino'].map(n => [n, configurarUbicacion(form, n)]));
    const marcas = new Map();
    let activo = 'origen', mapa, version = 0;
    const botones = [...form.querySelectorAll('[data-marcar]')];
    function activar(n) {
        activo = n;
        botones.forEach(b => {
            b.setAttribute('aria-pressed', String(b.dataset.marcar === n));
            b.classList.toggle('btn-primary', b.dataset.marcar === n);
            b.classList.toggle('btn-outline-primary', b.dataset.marcar !== n);
        });
    }
    function actualizar(n) {
        if (!mapa) return;
        const c = campos.get(n);
        if (!c.latitud.value || !c.longitud.value) {
            if (marcas.has(n)) {mapa.removeLayer(marcas.get(n)); marcas.delete(n);}
            return;
        }
        const pos = [Number(c.latitud.value), Number(c.longitud.value)];
        if (marcas.has(n)) marcas.get(n).setLatLng(pos);
        else {
            const marca = L.marker(pos, {draggable: true, icon: iconoMarcador(n === 'origen' ? 'A' : 'B', n)}).addTo(mapa);
            marca.bindTooltip(n === 'origen' ? 'Origen' : 'Destino');
            marca.on('dragend', () => {version++; const p = marca.getLatLng(); elegir(n, p.lat, p.lng);});
            marcas.set(n, marca);
        }
        if (marcas.size > 1) mapa.fitBounds(L.featureGroup([...marcas.values()]).getBounds().pad(.3), {maxZoom: 16});
        else mapa.setView(pos, 15);
    }
    function elegir(n, lat, lon, texto) {
        campos.get(n).seleccionar(texto || (n === 'origen' ? 'Origen elegido en el mapa' : 'Destino elegido en el mapa'), lat.toFixed(6), lon.toFixed(6));
        estado.textContent = (n === 'origen' ? 'Origen' : 'Destino') + ' seleccionado. Puedes ajustar el punto moviendo el marcador.';
    }
    for (const [n,c] of campos) {
        c.texto.addEventListener('ubicacion', () => actualizar(n));
        c.texto.addEventListener('input', () => {version++; actualizar(n);});
        c.texto.addEventListener('focus', () => activar(n));
    }
    botones.forEach(b => b.addEventListener('click', () => {
        activar(b.dataset.marcar);
        estado.textContent = 'Toca el mapa para elegir el ' + activo + '.';
    }));
    document.querySelector('#intercambiar-trayecto').addEventListener('click', () => {
        version++;
        const a = campos.get('origen'), b = campos.get('destino');
        const copia = [a.texto.value, a.latitud.value, a.longitud.value];
        a.seleccionar(b.texto.value,b.latitud.value,b.longitud.value);
        b.seleccionar(...copia);
        estado.textContent = 'Origen y destino intercambiados.';
    });
    if (typeof L !== 'undefined') {
        mapa = L.map('mapa-trayecto', {scrollWheelZoom: false}).setView([40.4168,-3.7038], 11);
        agregarCapaBase(mapa);
        mapa.on('click', e => {
            version++;
            const n = activo;
            elegir(n,e.latlng.lat,e.latlng.lng);
            if(n === 'origen' && !campos.get('destino').latitud.value) {
                activar('destino'); estado.textContent = 'Origen listo. Ahora toca el mapa para elegir el destino.';
            }
        });
        campos.forEach((c,n) => actualizar(n));
    } else {
        document.querySelector('#mapa-trayecto').hidden = true;
        botones.forEach(b => b.disabled = true);
        estado.textContent = 'El mapa no está disponible. Puedes buscar una dirección o usar tu ubicación actual.';
    }
    form.querySelectorAll('[data-ubicacion-actual]').forEach(b => b.addEventListener('click', () => {
        if (!navigator.geolocation) {estado.textContent = 'Tu navegador no admite ubicación. Busca una dirección o elige un punto en el mapa.'; return;}
        const n = b.dataset.ubicacionActual, solicitud = ++version;
        activar(n); b.disabled = true; estado.textContent = 'Obteniendo tu ubicación…';
        navigator.geolocation.getCurrentPosition(p => {
            b.disabled = false;
            if (solicitud !== version) return;
            elegir(n,p.coords.latitude,p.coords.longitude,'Mi ubicación actual');
            estado.textContent = 'Ubicación seleccionada (precisión aproximada: ' + Math.round(p.coords.accuracy) + ' m). Comprueba el punto antes de guardar.';
        }, e => {
            b.disabled = false;
            if(solicitud !== version) return;
            estado.textContent = e.code === 1 ? 'Permiso de ubicación denegado. Puedes buscar una dirección o tocar el mapa.' : 'No se pudo obtener tu ubicación. Inténtalo otra vez o busca una dirección.';
        }, {enableHighAccuracy:true, timeout:12000, maximumAge:0});
    }));
});
