package week_3.controller;

import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import week_3.dto.ApiDtos.LoginRequest;
import week_3.dto.ApiDtos.TokenResponse;
import week_3.security.JwtService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthenticationManager manager;
    private final JwtService jwt;

    public AuthController(AuthenticationManager m, JwtService j) {
        manager = m;
        jwt = j;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest r) {
        manager.authenticate(new UsernamePasswordAuthenticationToken(r.username(), r.password()));
        return new TokenResponse(jwt.create(r.username()), "Bearer");
    }
}