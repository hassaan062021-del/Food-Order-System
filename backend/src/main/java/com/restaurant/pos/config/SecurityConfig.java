package com.restaurant.pos.config;

import com.restaurant.pos.service.CustomUserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .authorizeHttpRequests(auth -> auth
                // Public resources
                .requestMatchers("/", "/index.html", "/menu.html", "/login.html", "/register.html").permitAll()
                .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/events/subscribe").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/menu/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/categories").permitAll()

                // Customer endpoints
                .requestMatchers("/cart.html", "/orders.html").authenticated()
                .requestMatchers("/api/orders/my-orders").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/orders").authenticated()

                // Kitchen endpoints
                .requestMatchers("/kitchen/**").hasAnyRole("KITCHEN_STAFF", "ADMIN", "MANAGER")
                .requestMatchers("/api/kitchen/**").hasAnyRole("KITCHEN_STAFF", "ADMIN", "MANAGER")

                // POS endpoints
                .requestMatchers("/pos/**").hasAnyRole("ADMIN", "MANAGER", "CASHIER", "WAITER")
                .requestMatchers(HttpMethod.GET, "/api/tables", "/api/tables/*").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/api/tables/*").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/tables/**").hasAnyRole("ADMIN", "MANAGER", "WAITER", "CASHIER")
                .requestMatchers("/api/billing/**").hasAnyRole("ADMIN", "MANAGER", "CASHIER")
                .requestMatchers("/api/orders/active").hasAnyRole("ADMIN", "MANAGER", "CASHIER", "WAITER", "KITCHEN_STAFF")
                .requestMatchers(HttpMethod.PUT, "/api/orders/*/status").hasAnyRole("ADMIN", "MANAGER", "CASHIER", "WAITER", "KITCHEN_STAFF")

                // Admin-only endpoints
                .requestMatchers("/api/reports/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/menu/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.PUT, "/api/menu/**").hasAnyRole("ADMIN", "MANAGER")
                .requestMatchers(HttpMethod.DELETE, "/api/menu/**").hasRole("ADMIN")
                .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "MANAGER")

                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/api/auth/login")
                .defaultSuccessUrl("/api/auth/login-success", true)
                .failureUrl("/login.html?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessUrl("/login.html?logout=true")
                .permitAll()
            )
            .userDetailsService(userDetailsService);

        return http.build();
    }
}
