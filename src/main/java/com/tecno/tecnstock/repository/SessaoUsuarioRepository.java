package com.tecno.tecnstock.repository;

import com.tecno.tecnstock.model.SessaoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface SessaoUsuarioRepository extends JpaRepository<SessaoUsuario, String> {

    @Modifying
    @Query("delete from SessaoUsuario s where s.expiraEm < :agora")
    int apagarExpiradas(@Param("agora") LocalDateTime agora);

    @Modifying
    @Query("delete from SessaoUsuario s where s.idUsuario = :idUsuario")
    int apagarDoUsuario(@Param("idUsuario") Integer idUsuario);
}
