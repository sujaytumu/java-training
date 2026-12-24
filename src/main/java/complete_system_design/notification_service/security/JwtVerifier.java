package complete_system_design.notification_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;

// This service does NOT issue tokens and has no user list. It only checks tokens issued by hr-core.
// How: same HMAC secret (JWT_SECRET). Verifying the signature proves hr-core created the token and nobody changed it.
// (Learning shortcut: production systems use asymmetric keys, so services need only a PUBLIC key.)
@Component
public class JwtVerifier {
    private final SecretKey key;

    public JwtVerifier(@Value("${security.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    // Throws if the signature is wrong or the token has expired.
    public Claims claims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
