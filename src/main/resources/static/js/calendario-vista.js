document.addEventListener('DOMContentLoaded', () => {
    const source = document.querySelector('[data-cal-source]');
    const gridEl = document.getElementById('cal-grid');
    const titleEl = document.getElementById('cal-mes-titulo');
    const eventsEl = document.getElementById('cal-eventos-vista');
    const filterInfoEl = document.getElementById('cal-filtro-info');
    const clearBtn = document.getElementById('cal-ver-todos');
    if (!source || !gridEl || !titleEl || !eventsEl) return;

    const eventos = Array.from(source.querySelectorAll('[data-cal-item]')).map((el) => ({
        fecha: el.dataset.fecha || '',
        hora: el.dataset.hora || '',
        titulo: el.dataset.titulo || '',
        lugar: el.dataset.lugar || '',
        url: el.dataset.url || '',
        accionTexto: el.dataset.accionTexto || 'Ver ruta',
        resumen: el.dataset.resumen || '',
        esDesplazamiento: el.dataset.desplazamiento === 'true' || (el.dataset.titulo || '').startsWith('Desplazamiento:')
    })).filter((e) => e.fecha);

    const porFecha = new Map();
    eventos.forEach((ev) => {
        if (!porFecha.has(ev.fecha)) porFecha.set(ev.fecha, []);
        porFecha.get(ev.fecha).push(ev);
    });

    const hoy = new Date();
    const hoyIso = `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;

    let mesActual = hoy.getMonth();
    let anioActual = hoy.getFullYear();
    if (eventos.length > 0) {
        const primero = eventos[0].fecha.split('-').map(Number);
        if (primero.length === 3) {
            anioActual = primero[0];
            mesActual = primero[1] - 1;
        }
    }

    let fechaSeleccionada = null;
    let vista = 'lista'; // 'lista' | 'tablero'

    const meses = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];
    const diasSemana = ['L', 'M', 'X', 'J', 'V', 'S', 'D'];
    const formatoDiaLargo = new Intl.DateTimeFormat('es-ES', { weekday: 'long', day: 'numeric', month: 'long' });
    const formatoDiaCorto = new Intl.DateTimeFormat('es-ES', { weekday: 'short', day: 'numeric', month: 'short' });

    const parseIso = (iso) => {
        const [y, m, d] = iso.split('-').map(Number);
        return new Date(y, m - 1, d);
    };

    const renderCalendar = () => {
        titleEl.textContent = `${meses[mesActual]} ${anioActual}`;
        gridEl.innerHTML = '';

        diasSemana.forEach((d) => {
            const h = document.createElement('div');
            h.className = 'cal-dow';
            h.textContent = d;
            gridEl.appendChild(h);
        });

        const primerDia = new Date(anioActual, mesActual, 1);
        const offset = (primerDia.getDay() + 6) % 7; // Lunes = 0
        for (let i = 0; i < offset; i++) {
            const empty = document.createElement('div');
            empty.className = 'cal-day empty';
            gridEl.appendChild(empty);
        }

        const totalDias = new Date(anioActual, mesActual + 1, 0).getDate();
        for (let d = 1; d <= totalDias; d++) {
            const iso = `${anioActual}-${String(mesActual + 1).padStart(2, '0')}-${String(d).padStart(2, '0')}`;
            const delDia = porFecha.get(iso) || [];
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'cal-day';
            if (delDia.length > 0) btn.classList.add('has-ev');
            if (iso === hoyIso) btn.classList.add('today');
            if (iso === fechaSeleccionada) btn.classList.add('sel');
            btn.setAttribute('aria-label', `${d} de ${meses[mesActual]} (${delDia.length} eventos)`);

            const num = document.createElement('span');
            num.textContent = String(d);
            btn.appendChild(num);

            const dots = document.createElement('span');
            dots.className = 'cal-dots';
            if (delDia.length > 0) {
                if (delDia.length <= 3) {
                    delDia.forEach(() => {
                        const dot = document.createElement('span');
                        dot.className = 'cal-dot';
                        dots.appendChild(dot);
                    });
                } else {
                    const count = document.createElement('span');
                    count.className = 'cal-count';
                    count.textContent = `${delDia.length}`;
                    dots.appendChild(count);
                }
            }
            btn.appendChild(dots);

            btn.addEventListener('click', () => {
                fechaSeleccionada = fechaSeleccionada === iso ? null : iso;
                renderCalendar();
                renderEvents();
            });
            gridEl.appendChild(btn);
        }
    };

    const crearFilaEvento = (ev) => {
        const row = document.createElement('article');
        row.className = 'agenda-event-row' + (ev.esDesplazamiento ? ' es-desplazamiento' : '');

        const time = document.createElement('div');
        time.className = 'agenda-event-time';
        time.textContent = ev.hora;
        row.appendChild(time);

        const body = document.createElement('div');
        body.className = 'agenda-event-body';

        const titleWrap = document.createElement('div');
        titleWrap.className = 'd-flex flex-wrap align-items-center gap-2';

        const title = document.createElement('span');
        title.className = 'agenda-event-title';
        title.textContent = ev.titulo;
        titleWrap.appendChild(title);

        if (ev.esDesplazamiento) {
            const chip = document.createElement('span');
            chip.className = 'chip-estado chip-horario';
            chip.textContent = 'Desplazamiento';
            titleWrap.appendChild(chip);
        }
        body.appendChild(titleWrap);

        const meta = document.createElement('div');
        meta.className = 'agenda-event-meta';
        meta.textContent = ev.lugar ? ev.lugar : 'Sin ubicación';
        body.appendChild(meta);

        if (ev.resumen) {
            const res = document.createElement('div');
            res.className = 'sm mt-1';
            res.textContent = ev.resumen;
            body.appendChild(res);
        }

        row.appendChild(body);

        if (ev.url) {
            const link = document.createElement('a');
            link.className = 'btn btn-sm btn-outline-primary flex-shrink-0';
            link.href = ev.url;
            link.textContent = ev.accionTexto;
            row.appendChild(link);
        }

        return row;
    };

    const renderEvents = () => {
        eventsEl.innerHTML = '';

        const fechas = Array.from(porFecha.keys()).sort();
        const fechasVisibles = fechaSeleccionada ? fechas.filter((f) => f === fechaSeleccionada) : fechas;

        if (filterInfoEl) {
            if (fechaSeleccionada) {
                const d = parseIso(fechaSeleccionada);
                filterInfoEl.textContent = `Mostrando: ${formatoDiaLargo.format(d)}`;
            } else {
                filterInfoEl.textContent = `${eventos.length} eventos en ${fechas.length} días`;
            }
        }
        if (clearBtn) {
            clearBtn.hidden = !fechaSeleccionada;
        }

        if (fechasVisibles.length === 0) {
            const empty = document.createElement('div');
            empty.className = 'text-center py-4 mute';
            empty.textContent = fechaSeleccionada
                ? 'No hay eventos programados para este día.'
                : 'No hay próximos eventos con hora.';
            eventsEl.appendChild(empty);
            return;
        }

        if (vista === 'tablero') {
            const board = document.createElement('div');
            board.className = 'cal-week-grid';
            fechasVisibles.forEach((f) => {
                const lista = porFecha.get(f) || [];
                const col = document.createElement('div');
                col.className = 'cal-week-col' + (f === hoyIso ? ' today' : '');

                const head = document.createElement('div');
                head.className = 'cal-week-col-head';
                const dayName = document.createElement('strong');
                dayName.textContent = f === hoyIso ? 'Hoy' : formatoDiaCorto.format(parseIso(f));
                const badge = document.createElement('span');
                badge.className = 'chip-estado chip-neutro';
                badge.textContent = `${lista.length}`;
                head.append(dayName, badge);
                col.appendChild(head);

                lista.forEach((ev) => {
                    const card = document.createElement('div');
                    card.className = 'cal-week-card' + (ev.esDesplazamiento ? ' es-desplazamiento' : '');

                    const t = document.createElement('time');
                    t.textContent = ev.hora;
                    const tit = document.createElement('strong');
                    tit.className = 'sm';
                    tit.textContent = ev.titulo;
                    const lug = document.createElement('span');
                    lug.className = 'mute sm';
                    lug.textContent = ev.lugar || 'Sin ubicación';
                    card.append(t, tit, lug);

                    if (ev.url) {
                        const a = document.createElement('a');
                        a.className = 'btn btn-sm btn-outline-primary mt-1';
                        a.href = ev.url;
                        a.textContent = ev.accionTexto;
                        card.appendChild(a);
                    }
                    col.appendChild(card);
                });
                board.appendChild(col);
            });
            eventsEl.appendChild(board);
            return;
        }

        const stack = document.createElement('div');
        stack.className = 'd-grid gap-4';
        fechasVisibles.forEach((f) => {
            const lista = porFecha.get(f) || [];
            const group = document.createElement('section');
            group.className = 'agenda-day-group';

            const header = document.createElement('div');
            header.className = 'agenda-day-header';
            const h3 = document.createElement('h3');
            h3.textContent = f === hoyIso ? `Hoy · ${formatoDiaLargo.format(parseIso(f))}` : formatoDiaLargo.format(parseIso(f));
            const count = document.createElement('span');
            count.className = 'chip-estado chip-neutro';
            count.textContent = `${lista.length} ${lista.length === 1 ? 'evento' : 'eventos'}`;
            header.append(h3, count);
            group.appendChild(header);

            lista.forEach((ev) => group.appendChild(crearFilaEvento(ev)));
            stack.appendChild(group);
        });
        eventsEl.appendChild(stack);
    };

    const prevBtn = document.getElementById('cal-prev');
    const nextBtn = document.getElementById('cal-next');
    const todayBtn = document.getElementById('cal-today');

    if (prevBtn) prevBtn.addEventListener('click', () => {
        mesActual--;
        if (mesActual < 0) { mesActual = 11; anioActual--; }
        renderCalendar();
    });
    if (nextBtn) nextBtn.addEventListener('click', () => {
        mesActual++;
        if (mesActual > 11) { mesActual = 0; anioActual++; }
        renderCalendar();
    });
    if (todayBtn) todayBtn.addEventListener('click', () => {
        mesActual = hoy.getMonth();
        anioActual = hoy.getFullYear();
        fechaSeleccionada = hoyIso;
        renderCalendar();
        renderEvents();
    });
    if (clearBtn) clearBtn.addEventListener('click', () => {
        fechaSeleccionada = null;
        renderCalendar();
        renderEvents();
    });

    document.querySelectorAll('[data-cal-view]').forEach((btn) => {
        btn.addEventListener('click', () => {
            vista = btn.dataset.calView;
            document.querySelectorAll('[data-cal-view]').forEach((b) => b.classList.toggle('on', b === btn));
            renderEvents();
        });
    });

    renderCalendar();
    renderEvents();
});
