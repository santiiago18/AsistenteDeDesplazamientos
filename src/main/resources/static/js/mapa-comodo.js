function prepararMapaComodo(mapa) {
    const contenedor = mapa.getContainer();
    const leaflet = window.L;
    if (!leaflet || contenedor.dataset.mapaComodo) return;
    contenedor.dataset.mapaComodo = 'true';
    let ampliado = false, scrollAnterior = '', focoAnterior;
    const control = leaflet.control({position:'topright'});
    let boton;
    function redimensionar() {requestAnimationFrame(() => mapa.invalidateSize({pan:false}));}
    function ampliar(valor) {
        ampliado = valor;
        if(valor) {
            focoAnterior = document.activeElement;
            scrollAnterior = document.body.style.overflow;
            document.body.style.overflow = 'hidden';
        } else document.body.style.overflow = scrollAnterior;
        contenedor.classList.toggle('mapa-ampliado',valor);
        boton.innerHTML = valor ? '<span class="material-symbols-outlined" aria-hidden="true">close_fullscreen</span> Reducir mapa' : '<span class="material-symbols-outlined" aria-hidden="true">open_in_full</span> Ampliar mapa';
        boton.setAttribute('aria-expanded',String(valor));
        if(valor) {mapa.scrollWheelZoom.enable();boton.focus();}
        else if(focoAnterior?.isConnected) focoAnterior.focus();
        redimensionar();
    }
    control.onAdd = () => {
        const caja = leaflet.DomUtil.create('div','leaflet-bar mapa-control-comodo');
        boton = document.createElement('button');boton.type='button';
        boton.innerHTML='<span class="material-symbols-outlined" aria-hidden="true">open_in_full</span> Ampliar mapa';boton.setAttribute('aria-expanded','false');
        boton.title='Ampliar mapa. Pulsa Escape para volver.';
        caja.append(boton);
        leaflet.DomEvent.disableClickPropagation(caja);
        leaflet.DomEvent.disableScrollPropagation(caja);
        boton.addEventListener('click',()=>ampliar(!ampliado));
        return caja;
    };
    control.addTo(mapa);
    const ayuda=leaflet.control({position:'bottomleft'});
    ayuda.onAdd=()=>{const texto=leaflet.DomUtil.create('div','mapa-ayuda-rueda');texto.textContent='Clic para activar zoom · rueda para acercar o alejar';return texto;};
    ayuda.addTo(mapa);
    const activar=()=>mapa.scrollWheelZoom.enable();
    const desactivar=()=>{if(!ampliado) mapa.scrollWheelZoom.disable();};
    const salir=e=>{if(!contenedor.contains(e.target)) desactivar();};
    const teclado=e=>{
        if(e.key==='Escape') {if(ampliado) ampliar(false);mapa.scrollWheelZoom.disable();}
        if(e.key==='Tab'&&ampliado) {
            const elementos=[...contenedor.querySelectorAll('button,a[href],input,select,[tabindex="0"]')].filter(el=>!el.disabled&&el.getClientRects().length);
            const primero=elementos[0],ultimo=elementos.at(-1);
            if(e.shiftKey&&document.activeElement===primero){e.preventDefault();ultimo?.focus();}
            else if(!e.shiftKey&&document.activeElement===ultimo){e.preventDefault();primero?.focus();}
        }
    };
    contenedor.addEventListener('click',activar);
    contenedor.addEventListener('focusin',activar);
    contenedor.addEventListener('mouseleave',desactivar);
    document.addEventListener('pointerdown',salir);
    document.addEventListener('keydown',teclado);
    mapa.once('unload',()=>{
        if(ampliado) document.body.style.overflow=scrollAnterior;
        delete contenedor.dataset.mapaComodo;
        contenedor.classList.remove('mapa-ampliado');
        contenedor.removeEventListener('click',activar);
        contenedor.removeEventListener('focusin',activar);
        contenedor.removeEventListener('mouseleave',desactivar);
        document.removeEventListener('pointerdown',salir);
        document.removeEventListener('keydown',teclado);
    });
}
