document.addEventListener('DOMContentLoaded', () => {
    const menuBtn = document.getElementById('menu-btn');
    const drawer = document.getElementById('nav-drawer');
    const scrim = document.getElementById('nav-scrim');
    const drawerClose = document.getElementById('drawer-close');
    const profBtn = document.getElementById('perfil-btn');
    const profMenu = document.getElementById('perfil-dd');

    const closeAll = () => {
        if (drawer) drawer.classList.remove('on');
        if (scrim) scrim.classList.remove('on');
        if (profMenu) profMenu.classList.remove('on');
        if (menuBtn) menuBtn.setAttribute('aria-expanded', 'false');
        if (profBtn) profBtn.setAttribute('aria-expanded', 'false');
    };

    if (menuBtn && drawer && scrim) {
        menuBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            const open = drawer.classList.toggle('on');
            scrim.classList.toggle('on', open);
            menuBtn.setAttribute('aria-expanded', String(open));
            if (profMenu) profMenu.classList.remove('on');
        });
        scrim.addEventListener('click', closeAll);
    }

    if (drawerClose) {
        drawerClose.addEventListener('click', closeAll);
    }

    if (profBtn && profMenu) {
        profBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            const open = profMenu.classList.toggle('on');
            profBtn.setAttribute('aria-expanded', String(open));
            if (drawer) drawer.classList.remove('on');
            if (scrim) scrim.classList.remove('on');
        });
    }

    document.addEventListener('click', (e) => {
        if (profMenu && profMenu.classList.contains('on') && !e.target.closest('#perfil-dd') && !e.target.closest('#perfil-btn')) {
            profMenu.classList.remove('on');
            if (profBtn) profBtn.setAttribute('aria-expanded', 'false');
        }
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') {
            closeAll();
        }
    });

    if (drawer) {
        const path = window.location.pathname;
        drawer.querySelectorAll('a[data-ruta]').forEach((link) => {
            const ruta = link.getAttribute('data-ruta');
            if (ruta === '/hoy' && (path === '/' || path === '/hoy')) {
                link.classList.add('cur');
            } else if (ruta !== '/hoy' && path.startsWith(ruta)) {
                link.classList.add('cur');
            }
        });
    }
});
