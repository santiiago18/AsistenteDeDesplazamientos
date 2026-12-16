package com.miapp.movilidad.security;

import com.miapp.movilidad.config.SeguridadConfig;
import com.miapp.movilidad.controller.AccesoController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AccesoController.class, properties = {
        "app.google-calendar.client-id=", "app.google-calendar.client-secret=",
        "app.google-login.redirect-uri=http://127.0.0.1:8080/login/oauth2/code/google"
})
@Import(SeguridadConfig.class)
class LoginSinConfiguracionTest {
    @Autowired MockMvc mvc;
    @MockitoBean UsuarioActual actual;
    @MockitoBean GoogleOidcService google;
    @MockitoBean AccesoDatosInterceptor acceso;
    @MockitoBean com.miapp.movilidad.config.DatosIniciales iniciales;

    @Test
    void sinCredencialesMuestraAvisoYNoAbreElRestoDeLaApp() throws Exception {
        org.mockito.Mockito.when(acceso.preHandle(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any())).thenReturn(true);
        mvc.perform(get("/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("El acceso con Google aún no está disponible")))
                .andExpect(content().string(not(containsString("Continuar con Google"))));
        mvc.perform(get("/perfil")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }
}
