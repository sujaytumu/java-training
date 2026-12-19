package week_11.hr_core.controller;

import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import week_11.hr_core.dto.ApiDtos.LoginRequest;
import week_11.hr_core.dto.ApiDtos.TokenResponse;
import week_11.hr_core.security.JwtService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    //authman validates name,pass && jwtserv give jwt after sucess
    private final AuthenticationManager manager;
    private final JwtService jwt;

    //con DI:
    public AuthController(AuthenticationManager m, JwtService j) {
        manager = m;
        jwt = j;
    }

    @PostMapping("/login")
    //@valid...utomTICAlly validtaes inc req, before cont
    public TokenResponse login(@Valid @RequestBody LoginRequest r) {
        manager.authenticate(new UsernamePasswordAuthenticationToken(r.username(), r.password()));
        return new TokenResponse(jwt.create(r.username()), "Bearer");
    }
}