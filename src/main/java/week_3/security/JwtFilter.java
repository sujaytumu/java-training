package week_3.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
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
//filter is executed once per request(check http req before reach controller)
public class JwtFilter extends OncePerRequestFilter {
    private final JwtService jwt;
    private final UserDetailsService users;

    //DI
    public JwtFilter(JwtService j, UserDetailsService u) {
        jwt = j;
        users = u;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
        String h = req.getHeader("Authorization");
        //token starts with bearer, http authentn scheme
        //if authentication==null(alreayd authenticated0, ignore it
        if (h != null && h.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null)
            try {
                //get username && details " Bearer"==7 chars,
                //so from 8th char, string denotes token
                UserDetails u = users.loadUserByUsername(jwt.subject(h.substring(7)));
                var a = new UsernamePasswordAuthenticationToken(u, null, u.getAuthorities());
                a.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                SecurityContextHolder.getContext().setAuthentication(a);
            } catch (RuntimeException ex) {
                ex.printStackTrace(); // TEMPORARY DEBUGGING
                SecurityContextHolder.clearContext();
            }

        //this req done, go check with nxt filters
        chain.doFilter(req, res);
    }
}