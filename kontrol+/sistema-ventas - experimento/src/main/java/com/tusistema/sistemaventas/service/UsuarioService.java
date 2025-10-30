package com.tusistema.sistemaventas.service; // Reemplaza con tu paquete

import com.tusistema.sistemaventas.model.Usuario; // Reemplaza con tu paquete
import com.tusistema.sistemaventas.repository.UsuarioRepository; // Reemplaza con tu paquete
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime; // <-- AÑADIR IMPORT
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID; // <-- AÑADIR IMPORT
import java.util.stream.Collectors;

@Service
public class UsuarioService {

    private static final Logger logger = LoggerFactory.getLogger(UsuarioService.class);
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    // --- Roles (Asegúrate de tener un rol para la demo si quieres limitar permisos) ---
    private static final List<String> ROLES_DISPONIBLES = Arrays.asList(
            "ROLE_ADMIN",
            "ROLE_VENDEDOR",
            "ROLE_DEMO" // <-- AÑADIR ROL DEMO
    );
    private static final String DEFAULT_ROLE = "ROLE_VENDEDOR";
    private static final String DEMO_ROLE = "ROLE_DEMO"; // <-- Rol para usuarios demo

    @Autowired
    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // --- (Métodos obtenerTodos, obtenerPorId, obtenerPorUsername, guardarUsuario (admin), eliminarUsuario, validaciones, etc. SIN CAMBIOS) ---
    // ...
    @Transactional(readOnly = true)
    public List<Usuario> obtenerTodosLosUsuarios() { /*...*/ return usuarioRepository.findAll(); }
    @Transactional(readOnly = true)
    public Optional<Usuario> obtenerUsuarioPorId(String id) { /*...*/ return usuarioRepository.findById(id); }
    @Transactional(readOnly = true)
    public Optional<Usuario> obtenerUsuarioPorUsername(String username) { /*...*/ return usuarioRepository.findByUsername(username); }
    @Transactional
    public Usuario guardarUsuario(Usuario usuario, String rawPassword) { /*...*/ return usuarioRepository.save(usuario); }
    @Transactional
    public void eliminarUsuario(String id) { /*...*/ usuarioRepository.deleteById(id); }
    @Transactional(readOnly = true)
    public boolean existePorUsername(String username) { return usuarioRepository.existsByUsername(username); }
    @Transactional(readOnly = true)
    public boolean existePorEmail(String email) { return usuarioRepository.existsByEmail(email); }
    @Transactional(readOnly = true)
    public List<String> obtenerTodosLosRolesDisponibles() { return new ArrayList<>(ROLES_DISPONIBLES); }

    // --- (Método registrarNuevoUsuario (público) SIN CAMBIOS) ---
    @Transactional
    public Usuario registrarNuevoUsuario(Usuario usuario) throws Exception { /*...*/ return usuarioRepository.save(usuario); }

    // ============================================
    // == MÉTODO NUEVO PARA CREAR USUARIO DEMO ==
    // ============================================
    /**
     * Crea un nuevo usuario temporal para la demo.
     * Genera credenciales únicas y establece un tiempo de expiración.
     * @return El objeto Usuario demo creado y guardado.
     */
    @Transactional
    public Usuario createAndSaveDemoUser() {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8); // Sufijo aleatorio
        String demoUsername = "demo_" + uniqueSuffix;
        String demoPassword = UUID.randomUUID().toString(); // Contraseña temporal segura

        Usuario demoUser = new Usuario();
        demoUser.setUsername(demoUsername);
        demoUser.setPassword(passwordEncoder.encode(demoPassword)); // ¡Encriptar SIEMPRE!
        demoUser.setNombreCompleto("Usuario Demo");
        demoUser.setEmail(demoUsername + "@kontrolplus-demo.com"); // Email ficticio único
        demoUser.setRoles(Set.of(DEMO_ROLE)); // Asignar rol DEMO
        demoUser.setEnabled(true);

        // Marcar como usuario demo y establecer expiración (2 horas desde ahora)
        demoUser.setDemoUser(true);
        demoUser.setDemoExpiryTime(LocalDateTime.now().plusHours(2));

        Usuario savedDemoUser = usuarioRepository.save(demoUser);
        logger.info("Usuario Demo creado: {}, Expira: {}", savedDemoUser.getUsername(), savedDemoUser.getDemoExpiryTime());

        // Devolvemos el usuario con la contraseña SIN encriptar para el login programático
        // ¡CUIDADO! No guardes esta versión en la BD.
        savedDemoUser.setPassword(demoPassword); // Devolvemos la contraseña en texto plano SOLO para el login
        return savedDemoUser;
    }
}