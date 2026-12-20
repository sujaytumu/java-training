package complete_system_design.hr_core.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
//jwtservice creates and validates JWT tokens.
@Service
public class JwtService {
    private final SecretKey key;
    private final long minutes;

    //@value reads appl.prop
    public JwtService(@Value("${security.jwt.secret}") String secret, @Value("${security.jwt.expiration-minutes:30}") long m) {
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        minutes = m;
    }

    //jwt generate
    public String create(String user) {
        Instant now = Instant.now();
        return Jwts.builder().subject(user).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(minutes * 60))).signWith(key).compact();
    }

    // CSD Phase 1: token with a unique id (jti) and the user's roles.
    // jti lets us revoke ONE token (logout blacklist, Phase 2).
    // roles let other services authorise without asking this app who the user is.
    public String create(String user, List<String> roles) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user)
                .id(UUID.randomUUID().toString())
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(minutes * 60)))
                .signWith(key)
                .compact();
    }

    // CSD Phase 1: verify signature + expiry and return all claims (sub, jti, roles, exp...).
    public Claims claims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    //validate tokens(invalid token throws excepn)
    public String subject(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    }
}