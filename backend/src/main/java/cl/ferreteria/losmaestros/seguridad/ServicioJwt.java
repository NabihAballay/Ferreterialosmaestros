package cl.ferreteria.losmaestros.seguridad;

import cl.ferreteria.losmaestros.modelo.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ServicioJwt {

    private final SecretKey clave;
    private final long expiracionMs;

    public ServicioJwt(
            @Value("${app.jwt.secret}") String secretoBase64,
            @Value("${app.jwt.expiracion-ms}") long expiracionMs) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        if (expiracionMs <= 0) {
            throw new IllegalArgumentException("La expiración JWT debe ser mayor que cero.");
        }
        this.expiracionMs = expiracionMs;
    }

    public String generar(String email, Rol rol) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("rol", rol.name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plusMillis(expiracionMs)))
                .signWith(clave)
                .compact();
    }

    public Claims validarYObtenerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long expiracionEnSegundos() {
        return expiracionMs / 1000;
    }
}
