package week_3.security;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
@Component public class JwtFilter extends OncePerRequestFilter {
 private final JwtService jwt;private final UserDetailsService users;
 public JwtFilter(JwtService j,UserDetailsService u){jwt=j;users=u;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  String h=req.getHeader("Authorization");
  if(h!=null&&h.startsWith("Bearer ")&&SecurityContextHolder.getContext().getAuthentication()==null)try{
   UserDetails u=users.loadUserByUsername(jwt.subject(h.substring(7)));
   var a=new UsernamePasswordAuthenticationToken(u,null,u.getAuthorities());a.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));SecurityContextHolder.getContext().setAuthentication(a);
  }
  catch (RuntimeException ex) {
   ex.printStackTrace(); // TEMPORARY DEBUGGING
   SecurityContextHolder.clearContext();
  }
  //catch(RuntimeException ex){SecurityContextHolder.clearContext();}
  chain.doFilter(req,res);
 }
}