package complete_system_design.hr_core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
//jwtfilter checks incoming req for jwt
//authenticate user
@Component
//filter is executed once per request
public class JwtFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(JwtFilter.class);
    private final JwtService jwt;
    private final UserDetailsService users;
    private final TokenBlacklist blacklist;

    //DI
    public JwtFilter(JwtService j, UserDetailsService u, TokenBlacklist blacklist) {
        jwt = j;
        users = u;
        this.blacklist = blacklist;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String h = req.getHeader("Authorization");
        //token starts with bearer, http authentn scheme
        //if authentication==null(alreayd authenticated0, ignore it
        if (h != null && h.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null)
            try {
                //get username && details..." Bearer"==7 chars,
                //so from 8th char, string denotes token
                // CSD Phase 1+2: read the claims once, refuse logged-out tokens (Redis blacklist by jti).
                var claims = jwt.claims(h.substring(7));
                if (claims.getId() != null && blacklist.isRevoked(claims.getId())) {
                    throw new IllegalStateException("token revoked (logged out)");
                }
                // old (week 5): UserDetails u = users.loadUserByUsername(jwt.subject(h.substring(7)));
                UserDetails u = users.loadUserByUsername(claims.getSubject());
                var a = new UsernamePasswordAuthenticationToken(u, null, u.getAuthorities());
                a.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                SecurityContextHolder.getContext().setAuthentication(a);
            } catch (RuntimeException ex) {
                // old (week 5): ex.printStackTrace(); // TEMPORARY DEBUGGING
                // CSD Phase 1: one short WARN line instead of a full stack trace.
                log.warn("JWT rejected: {} ({})", ex.getClass().getSimpleName(), ex.getMessage());
                SecurityContextHolder.clearContext();
            }
        //catch(RuntimeException ex){SecurityContextHolder.clearContext();}
        chain.doFilter(req, res);
    }
}