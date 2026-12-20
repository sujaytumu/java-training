package complete_system_design.hr_core.controller;

import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import io.jsonwebtoken.Claims;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import complete_system_design.hr_core.dto.ApiDtos.LoginRequest;
import complete_system_design.hr_core.dto.ApiDtos.TokenResponse;
import complete_system_design.hr_core.security.JwtService;
import complete_system_design.hr_core.security.TokenBlacklist;
import complete_system_design.hr_core.service.LoginRateLimiter;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    //authman validates name,pass && jwtserv give jwt after sucess
    private final AuthenticationManager manager;
    private final JwtService jwt;
    private final LoginRateLimiter limiter;
    private final TokenBlacklist blacklist;

    //con DI:
    public AuthController(AuthenticationManager m, JwtService j, LoginRateLimiter limiter, TokenBlacklist blacklist) {
        manager = m;
        jwt = j;
        this.limiter = limiter;
        this.blacklist = blacklist;
    }

    @PostMapping("/login")
    //@valid...utomTICAlly validtaes inc req, before cont
    public TokenResponse login(@Valid @RequestBody LoginRequest r) {
        // CSD Phase 2a: max 5 attempts per minute per username (Redis counter).
        limiter.check(r.username());
        // CSD Phase 1: keep the Authentication so its roles can go inside the token.
        Authentication auth = manager.authenticate(new UsernamePasswordAuthenticationToken(r.username(), r.password()));
        var roles = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        // old (week 5): return new TokenResponse(jwt.create(r.username()), "Bearer");
        limiter.reset(r.username()); // successful login clears the counter
        return new TokenResponse(jwt.create(r.username(), roles), "Bearer");
    }

    // CSD Phase 2b: logout. The token's id goes into Redis until the token would have expired anyway.
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String header) {
        // JwtFilter already verified this token, so this only reads its claims again.
        Claims c = jwt.claims(header.substring(7));
        if (c.getId() != null) {
            try {
                blacklist.revoke(c.getId(), c.getExpiration().toInstant());
            } catch (RuntimeException e) {
                // Do not pretend the user is logged out when we could not record it.
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Logout could not be recorded. Try again.");
            }
        }
        return ResponseEntity.noContent().build();
    }
}