package com.tecno.tecnstock.config;

import com.tecno.tecnstock.model.PerfilUsuario;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Em um banco vazio (instalação nova) cria o primeiro administrador, senão ninguém conseguiria entrar.
 * Login: admin. Senha: variável de ambiente TECNOSTOCK_ADMIN_SENHA (padrão Admin@123 — troque no primeiro acesso).
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder encoder;
    private final String senhaInicial;

    public DataInitializer(UsuarioRepository usuarios, BCryptPasswordEncoder encoder,
                           @Value("${TECNOSTOCK_ADMIN_SENHA:Admin@123}") String senhaInicial) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.senhaInicial = senhaInicial;
    }

    @Override
    public void run(String... args) {
        if (usuarios.count() > 0) return;
        Usuario admin = new Usuario();
        admin.setCodigo("admin");
        admin.setNome("Administrador");
        admin.setSenha(encoder.encode(senhaInicial));
        admin.setPerfil(PerfilUsuario.ADMIN);
        admin.setAtivo(true);
        admin.setCriadoEm(DataHora.agora());
        usuarios.save(admin);
        log.warn("Banco sem usuários: administrador 'admin' criado. Troque a senha no primeiro acesso.");
    }
}
