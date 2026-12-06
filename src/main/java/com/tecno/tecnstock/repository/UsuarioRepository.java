package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.model.PerfilUsuario;
import com.tecno.tecnstock.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByCodigoIgnoreCase(String codigo);

    List<Usuario> findAllByOrderByCodigoAsc();

    long countByPerfilAndAtivoTrue(PerfilUsuario perfil);
}
