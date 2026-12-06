package com.tecno.tecnstock.config;

import com.tecno.tecnstock.model.SessaoUsuario;
import com.tecno.tecnstock.model.Usuario;
import com.tecno.tecnstock.repository.SessaoUsuarioRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import com.tecno.tecnstock.util.DataHora;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lê o cabeçalho "Authorization: Bearer <token>", confere a sessão no banco
 * e, se válida, registra o usuário e o perfil (ROLE_ADMIN / ROLE_FUNCIONARIO) na requisição.
 */
public class TokenAuthFilter extends OncePerRequestFilter {

    private final SessaoUsuarioRepository sessoes;
    private final UsuarioRepository usuarios;

    public TokenAuthFilter(SessaoUsuarioRepository sessoes, UsuarioRepository usuarios) {
        this.sessoes = sessoes;
        this.usuarios = usuarios;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String cabecalho = request.getHeader("Authorization");
        if (cabecalho != null && cabecalho.startsWith("Bearer ") && cabecalho.length() > 7) {
            String hash = SecurityUtils.sha256(cabecalho.substring(7).trim());
            Optional<SessaoUsuario> sessao = sessoes.findById(hash)
                    .filter(s -> s.getExpiraEm().isAfter(DataHora.agora()));

            if (sessao.isPresent()) {
                Optional<Usuario> usuario = usuarios.findById(sessao.get().getIdUsuario()).filter(Usuario::isAtivo);
                if (usuario.isPresent()) {
                    Usuario u = usuario.get();
                    UsuarioLogado logado = new UsuarioLogado(u.getId(), u.getCodigo(), u.nomeExibicao(), u.getPerfil(), hash);
                    var auth = new UsernamePasswordAuthenticationToken(logado, null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + u.getPerfil().name())));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
