package week_11.hr_core.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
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

    //validate tokens(invalid token throws excepn)
    public String subject(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    }
}