package cl.ferreteria.losmaestros.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class FiltroJwt extends OncePerRequestFilter {

    private final ServicioJwt servicioJwt;
    private final UserDetailsService userDetailsService;
    private final ManejadorErroresSeguridad manejadorErrores;

    public FiltroJwt(
            ServicioJwt servicioJwt,
            UserDetailsService userDetailsService,
            ManejadorErroresSeguridad manejadorErrores) {
        this.servicioJwt = servicioJwt;
        this.userDetailsService = userDetailsService;
        this.manejadorErrores = manejadorErrores;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest solicitud,
            HttpServletResponse respuesta,
            FilterChain cadena) throws ServletException, IOException {
        String encabezado = solicitud.getHeader("Authorization");
        if (encabezado == null || !encabezado.startsWith("Bearer ")) {
            cadena.doFilter(solicitud, respuesta);
            return;
        }

        UserDetails usuario;
        try {
            Claims claims = servicioJwt.validarYObtenerClaims(encabezado.substring(7));
            usuario = userDetailsService.loadUserByUsername(claims.getSubject());
        } catch (ExpiredJwtException excepcion) {
            SecurityContextHolder.clearContext();
            manejadorErrores.commence(solicitud, respuesta,
                    new org.springframework.security.authentication.BadCredentialsException(
                            "El token JWT ha expirado.", excepcion));
            return;
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException excepcion) {
            SecurityContextHolder.clearContext();
            manejadorErrores.commence(solicitud, respuesta,
                    new org.springframework.security.authentication.BadCredentialsException(
                            "El token JWT no es válido.", excepcion));
            return;
        }
        UsernamePasswordAuthenticationToken autenticacion =
                new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
        autenticacion.setDetails(new WebAuthenticationDetailsSource().buildDetails(solicitud));
        SecurityContextHolder.getContext().setAuthentication(autenticacion);
        cadena.doFilter(solicitud, respuesta);
    }
}
