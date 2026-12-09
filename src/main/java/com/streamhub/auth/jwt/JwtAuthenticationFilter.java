package com.streamhub.auth.jwt;

import com.streamhub.user.entity.User;
import com.streamhub.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/* Runs once for every HTTP request: if it carries a valid token, mark the request as logged in. */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // 1. No token: continue as an anonymous request
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);   // cut off "Bearer "

        try {
            // 2. Signature and expiry OK?netstat -ano | findstr :8080
            if (jwtService.isTokenValid(token)) {

                // 3. Who is it? Load them from the DB
                String email = jwtService.extractEmail(token);
                User user = userRepository.findByEmail(email).orElseThrow();

                // 3b. Disabled by an admin? Then the token no longer counts, even if it hasn't expired.
                if (!user.isEnabled()) {
                    filterChain.doFilter(request, response);   // continue as anonymous -> 401
                    return;
                }

                // 4. Their CURRENT role from the DB (not from the token), in the form Spring expects: "ROLE_USER".
                //    So when an admin changes someone's role, it applies on their next request.
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));

                // 5. Mark this request as logged in as that user
                var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            // Unknown user or anything else unexpected: stay anonymous
            SecurityContextHolder.clearContext();
        }

        // 6. Pass the request on to the next filter and the controller
        filterChain.doFilter(request, response);
    }
}
