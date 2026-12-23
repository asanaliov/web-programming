package mk.ukim.finki.wp.lab1.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {
    private final PasswordEncoder passwordEncoder;

    public WebSecurityConfig(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Bean
    public UserDetailsService userDetailsService(){
        UserDetails admin = User.builder()
                .username("admin")
                .password(this.passwordEncoder.encode("admin"))
                .roles("ADMIN")
                .build();

        UserDetails philJackson = User.builder()
                .username("phil.jackson")
                .password(this.passwordEncoder.encode("phil"))
                .roles("MANAGER")
                .build();

        UserDetails zeljkoObradovic = User.builder()
                .username("zeljko.obradovic")
                .password(this.passwordEncoder.encode("zeljko"))
                .roles("MANAGER")
                .build();

        UserDetails duskoVujosevic = User.builder()
                .username("dusko.vujosevic")
                .password(this.passwordEncoder.encode("dusko"))
                .roles("MANAGER")
                .build();

        UserDetails user1 = User.builder()
                .username("user1")
                .password(this.passwordEncoder.encode("user1"))
                .roles("USER")
                .build();

        UserDetails user2 = User.builder()
                .username("user2")
                .password(this.passwordEncoder.encode("user2"))
                .roles("USER")
                .build();
        UserDetails maintainer = User.builder()
                .username("maintainer")
                .password(this.passwordEncoder.encode("maintainer"))
                .roles("MAINTAINER")
                .build();

        return new InMemoryUserDetailsManager(admin, philJackson, zeljkoObradovic, duskoVujosevic, user1, user2, maintainer);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF stays on; only the H2 console and the servlets are excluded
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2/**", "/servlet/**"))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                // Checked top to bottom, the first match wins
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/", "/login", "/error", "/access-denied", "/css/**", "/images/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/teams", "/teamDetails").permitAll()
                        .requestMatchers("/teams/team-form", "/teams/add").hasAnyRole("ADMIN", "MANAGER", "MAINTAINER")
                        .requestMatchers("/teams/team-form/{id}", "/teams/edit/{id}", "/players").hasAnyRole("ADMIN", "MANAGER", "MAINTAINER")
                        .requestMatchers(HttpMethod.POST, "/teamDetails").hasAnyRole("ADMIN", "MANAGER", "MAINTAINER")
                        .requestMatchers("/teams/delete/{id}").hasRole("ADMIN")
                        .requestMatchers("/favorites/**").hasRole("USER")
                        .requestMatchers("/my-league/**").hasRole("MANAGER")
                        .requestMatchers("/h2/**", "/servlet/**").hasAnyRole("ADMIN", "MAINTAINER")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll()
                        .failureUrl("/login?error")
                        .successHandler((request, response, authentication) -> {
                            boolean isManager = authentication.getAuthorities().stream()
                                    .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
                            response.sendRedirect(isManager ? "/my-league" : "/teams");
                        })
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .clearAuthentication(true)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessUrl("/login?logout")
                )
                .exceptionHandling(ex -> ex.accessDeniedPage("/access-denied"));

        return http.build();
    }
}
