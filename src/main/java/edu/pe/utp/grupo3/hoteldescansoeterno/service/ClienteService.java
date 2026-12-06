package edu.pe.utp.grupo3.hoteldescansoeterno.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.pe.utp.grupo3.hoteldescansoeterno.dto.HuespedDTO;
import edu.pe.utp.grupo3.hoteldescansoeterno.exception.RecursoNoEncontradoException;
import edu.pe.utp.grupo3.hoteldescansoeterno.exception.ReglaNegocioException;
import edu.pe.utp.grupo3.hoteldescansoeterno.model.Huesped;
import edu.pe.utp.grupo3.hoteldescansoeterno.model.Rol;
import edu.pe.utp.grupo3.hoteldescansoeterno.model.Usuario;
import edu.pe.utp.grupo3.hoteldescansoeterno.repository.HuespedRepository;
import edu.pe.utp.grupo3.hoteldescansoeterno.repository.RolRepository;
import edu.pe.utp.grupo3.hoteldescansoeterno.repository.UsuarioRepository;

import java.util.List;


@Service
public class ClienteService {

    public static final String ROL_CLIENTE = "ROLE_CLIENTE";

    @Autowired private HuespedService    huespedService;
    @Autowired private HuespedRepository huespedRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository     rolRepository;
    @Autowired private PasswordEncoder   passwordEncoder;

  
    @Transactional
    public void registrar(HuespedDTO datos, String username,
                          String password, String confirmarPassword) {

        username = username == null ? "" : username.trim();

        if (!username.matches("^[A-Za-z0-9._]{4,30}$")) {
            throw new ReglaNegocioException(
                "El usuario debe tener entre 4 y 30 caracteres: letras, números, punto o guion bajo.");
        }
        if (password == null || password.length() < 8 || password.length() > 72) {
            throw new ReglaNegocioException(
                "La contraseña debe tener entre 8 y 72 caracteres.");
        }
        if (!password.equals(confirmarPassword)) {
            throw new ReglaNegocioException("Las contraseñas no coinciden.");
        }
        if (usuarioRepository.existsByUsername(username)) {
            throw new ReglaNegocioException("El nombre de usuario ya está en uso.");
        }

      
        datos.setEstado("Activo");
        Huesped huesped = huespedService.registrar(datos);

       
        Rol rol = rolRepository.findByNombre(ROL_CLIENTE)
            .orElseGet(() -> rolRepository.save(new Rol(ROL_CLIENTE)));

        Usuario usuario = new Usuario();
        usuario.setUsername(username);
        usuario.setPassword(passwordEncoder.encode(password));
        usuario.setActivo(true);
        usuario.setRoles(List.of(rol));
        usuario = usuarioRepository.save(usuario);

        huesped.setUsuario(usuario);
        huespedRepository.save(huesped);
    }

   
    @Transactional(readOnly = true)
    public Huesped huespedDe(String username) {
        return huespedRepository.findByUsuarioUsername(username)
            .orElseThrow(() -> new RecursoNoEncontradoException(
                "Tu cuenta no tiene un perfil de huésped asociado."));
    }
}
