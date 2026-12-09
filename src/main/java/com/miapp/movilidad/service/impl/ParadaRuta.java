package com.miapp.movilidad.service.impl;

import com.miapp.movilidad.repository.gtfs.ParadaGtfs;
import com.miapp.movilidad.repository.gtfs.RedGtfs;

record ParadaRuta(RedGtfs red, ParadaGtfs datos) {
}
