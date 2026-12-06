package com.tecno.tecnstock.config;

import com.tecno.tecnstock.repository.SessaoUsuarioRepository;
import com.tecno.tecnstock.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * Antes: qualquer pessoa com o link podia listar, alterar e apagar tudo pela API (permitAll).
 * Agora: as páginas HTML são públicas, mas TODA a API exige login, e as operações
 * administrativas exigem o perfil ADMIN (@PreAuthorize nos controllers).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           SessaoUsuarioRepository sessoes,
                                           UsuarioRepository usuarios) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API sem cookies: o token vai no cabeçalho, então não há CSRF
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .logout(l -> l.disable())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().permitAll())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                json(res, 401, "Sessão expirada ou inválida. Faça login novamente."))
                        .accessDeniedHandler((req, res, ex) ->
                                json(res, 403, "Você não tem permissão para esta operação.")))
                .addFilterBefore(new TokenAuthFilter(sessoes, usuarios), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void json(HttpServletResponse res, int status, String mensagem) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"erro\":\"" + mensagem + "\",\"status\":" + status + "}");
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
