document.addEventListener('DOMContentLoaded', () => {
    const modo = document.querySelector('#modo-salida');
    const bloque = document.querySelector('#hora-programada');
    const llegada = document.querySelector('#llegada');
    if (!modo || !bloque || !llegada) return;
    function actualizar() {
        const ahora = modo.value === 'true';
        bloque.hidden = ahora;
        llegada.disabled = ahora;
        llegada.required = !ahora;
    }
    modo.addEventListener('change', actualizar);
    actualizar();
});
