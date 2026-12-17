document.addEventListener('DOMContentLoaded', () => {
    const form = document.querySelector('#trayecto-ubicaciones');
    if (!form) return;
    const hora = form.elements.horaObjetivo, duracion = form.elements.minutosBase;
    const estado = document.querySelector('#estado-duracion');
    const recalcular = document.querySelector('#calcular-duracion');
    const grupo = document.querySelector('#horas-rapidas');
    const formato = d => String(d.getHours()).padStart(2,'0') + ':' + String(d.getMinutes()).padStart(2,'0');
    if (!hora.value) hora.value = formato(new Date());
    function pintarHoras() {
        const ahora = new Date(), siguiente = new Date(ahora);
        siguiente.setSeconds(0,0);
        siguiente.setMinutes(Math.floor(ahora.getMinutes()/5)*5+5);
        const opciones = [{texto:'Ahora · '+formato(ahora),valor:formato(ahora)}];
        for (let i=0;i<3;i++) {
            const fecha = new Date(siguiente.getTime()+i*300000);
            opciones.push({texto:formato(fecha)+(fecha.getDate()!==ahora.getDate()?' · mañana':''),valor:formato(fecha)});
        }
        grupo.replaceChildren();
        for (const opcion of opciones) {
            const b=document.createElement('button');b.type='button';b.textContent=opcion.texto;
            const elegida=hora.value.slice(0,5)===opcion.valor;
            b.className='btn btn-sm '+(elegida?'btn-primary':'btn-outline-secondary');
            b.setAttribute('aria-pressed',String(elegida));
            b.onclick=()=>{hora.value=opcion.valor;hora.dispatchEvent(new Event('change',{bubbles:true}));};
            grupo.append(b);
        }
        const otra=document.createElement('button');otra.type='button';otra.className='btn btn-sm btn-link';otra.textContent='Otra hora';
        otra.onclick=()=>{hora.focus();try{hora.showPicker?.();}catch(e){/* El campo sigue siendo editable. */}};
        grupo.append(otra);
    }
    hora.addEventListener('change',pintarHoras);pintarHoras();
    setInterval(pintarHoras,60000);
    let manual=!!duracion.value, revision=0, espera, solicitud;
    if(manual) estado.textContent='Duración guardada. Puedes editarla o recalcularla para este recorrido.';
    duracion.addEventListener('input',()=>{manual=true;revision++;solicitud?.abort();clearTimeout(espera);estado.textContent='Duración personalizada. Se guardará el valor que escribas.';});
    async function calcular() {
        const turno=++revision;
        solicitud?.abort();solicitud=new AbortController();
        const params=new URLSearchParams();
        for(const n of ['origen','destino']) {
            if(!form.elements[n+'Lat'].value || !form.elements[n+'Lon'].value) {
                duracion.value='';estado.textContent='Selecciona origen y destino para calcular. Puedes guardar sin duración.';return;
            }
            params.set(n,form.elements[n+'Nombre'].value);
            params.set(n+'Lat',form.elements[n+'Lat'].value);params.set(n+'Lon',form.elements[n+'Lon'].value);
        }
        duracion.value='';estado.textContent='Calculando la duración con las rutas disponibles…';
        const limite=setTimeout(()=>solicitud.abort(),25000);
        try {
            const r=await fetch('/rutas/duracion?'+params,{signal:solicitud.signal});
            if(!r.ok||r.redirected) throw Error('consulta');
            const dato=await r.json();
            if(turno!==revision||manual) return;
            if(dato.disponible) duracion.value=dato.minutos;
            estado.textContent=dato.mensaje;
        } catch(e) {
            if(turno===revision&&!manual) estado.textContent='No se pudo calcular. Puedes guardar sin duración, indicar los minutos o reintentar.';
        } finally {clearTimeout(limite);}
    }
    function programar() {
        revision++;solicitud?.abort();clearTimeout(espera);
        if(manual) {estado.textContent='Duración personalizada conservada. Pulsa calcular si quieres actualizarla para este recorrido.';return;}
        duracion.value='';espera=setTimeout(calcular,650);
    }
    for(const n of ['origen','destino']) {
        form.elements[n+'Nombre'].addEventListener('ubicacion',programar);
        form.elements[n+'Nombre'].addEventListener('input',programar);
    }
    recalcular.addEventListener('click',()=>{manual=false;clearTimeout(espera);calcular();});
    if(!manual) programar();
});
