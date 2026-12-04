package com.stepmatch;

import com.stepmatch.model.Usuario;
import com.stepmatch.model.Zapatilla;
import com.stepmatch.repository.UsuarioRepository;
import com.stepmatch.repository.ZapatillaRepository;
import com.stepmatch.security.JwtService;
import com.stepmatch.security.UsuarioDetailsService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

public abstract class PruebaIntegracionBase {

    protected static final String CLAVE = "StepMatch2026";
    protected static final String SESION_ACTIVA = "Cerrar sesión";

    private static String hashClave;

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected UsuarioRepository usuarioRepository;
    @Autowired
    protected ZapatillaRepository zapatillaRepository;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected UsuarioDetailsService usuarioDetailsService;
    @Autowired
    protected JwtService jwtService;

    protected Usuario ana;
    protected Usuario luis;

    @BeforeEach
    protected void reiniciarDatos() {
        zapatillaRepository.deleteAllInBatch();
        usuarioRepository.deleteAllInBatch();
        ana = crearUsuario("Ana Torres", "ana@stepmatch.pe");
        luis = crearUsuario("Luis Ramos", "luis@stepmatch.pe");
    }

    protected String hashClave() {
        if (hashClave == null) {
            hashClave = passwordEncoder.encode(CLAVE);
        }
        return hashClave;
    }

    protected Usuario crearUsuario(String nombre, String correo) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setContrasena(hashClave());
        return usuarioRepository.save(u);
    }

    protected Usuario crearAdmin(String nombre, String correo) {
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setCorreo(correo);
        u.setContrasena(hashClave());
        u.setRol(Usuario.ROL_ADMIN);
        return usuarioRepository.save(u);
    }

    protected Zapatilla nuevaZapatilla(Usuario dueno, String marca, String modelo,
                                       double talla, String pie, double precio, String estado) {
        Zapatilla z = new Zapatilla();
        z.setMarca(marca);
        z.setModelo(modelo);
        z.setTalla(talla);
        z.setPie(pie);
        z.setPrecio(precio);
        z.setEstado(estado);
        z.setDescripcion("Publicación de prueba");
        z.setUsuario(dueno);
        return z;
    }

    protected Zapatilla crearZapatilla(Usuario dueno, String marca, String modelo,
                                       double talla, String pie, double precio, String estado) {
        return zapatillaRepository.save(nuevaZapatilla(dueno, marca, modelo, talla, pie, precio, estado));
    }

    protected Zapatilla crearZapatilla(Usuario dueno, String marca, String modelo,
                                       double talla, String pie, double precio) {
        return crearZapatilla(dueno, marca, modelo, talla, pie, precio, "DISPONIBLE");
    }

    protected Zapatilla recargar(Zapatilla z) {
        return zapatillaRepository.findById(z.getId()).orElseThrow();
    }

    protected MockHttpSession sesionDe(Usuario u) {
        UserDetails detalles = usuarioDetailsService.loadUserByUsername(u.getCorreo());
        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(
                new UsernamePasswordAuthenticationToken(detalles, null, detalles.getAuthorities()));
        MockHttpSession sesion = new MockHttpSession();
        sesion.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
        return sesion;
    }

    protected String tokenDe(Usuario u) {
        return "Bearer " + jwtService.generarToken(usuarioDetailsService.loadUserByUsername(u.getCorreo()));
    }

    @SuppressWarnings("unchecked")
    protected static <T> T modelo(MvcResult resultado, String atributo) {
        return (T) resultado.getModelAndView().getModel().get(atributo);
    }
}
