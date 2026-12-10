package edu.pe.utp.grupo3.hoteldescansoeterno.config;

import edu.pe.utp.grupo3.hoteldescansoeterno.security.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;

import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Filtro JWT — se agrega a la cadena antes del filtro de formulario
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                )
                .authorizeHttpRequests(auth -> auth
                        // Rutas públicas — accesibles sin login
                        // /registro = autoregistro de clientes; /reservar = redirige según el rol
                        .requestMatchers("/habitaciones/**","/nosotros","/login","/registro","/reservar", "/css/**", "/js/**", "/img/**", "/").permitAll()
                        // Endpoint publico de login JWT
                        .requestMatchers("/api/auth/**").permitAll()
                        // API REST protegida con JWT - solo ADMIN
                        .requestMatchers("/api/**").hasRole("ADMIN")

                        // Área del cliente externo: solo CLIENTE (mínimo privilegio)
                        .requestMatchers("/mis-reservas/**").hasRole("CLIENTE")

                        // Gestión interna: el cliente NO entra a nada de esto
                        .requestMatchers("/huespedes/**").hasAnyRole("ADMIN","RECEPCIONISTA")
                        .requestMatchers("/reservas/anular").hasRole("ADMIN")
                        .requestMatchers("/reservas/**").hasAnyRole("ADMIN","RECEPCIONISTA")

                      
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        
                        .loginPage("/login")
                        
                        .loginProcessingUrl("/login")
                        
                        .successHandler((request, response, authentication) -> {
                            boolean personal = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                                            || a.getAuthority().equals("ROLE_RECEPCIONISTA"));
                            response.sendRedirect(request.getContextPath()
                                    + (personal ? "/reservas" : "/mis-reservas"));
                        })
                   
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                       
                        .logoutUrl("/logout")
                     
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
              
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/acceso-denegado")
                )
                
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/api/**")
                )
               
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                )
                
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
