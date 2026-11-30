package week_3.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ServiceLoggingAspect {
    private static final Logger log = LoggerFactory.getLogger(ServiceLoggingAspect.class);

    @Around("within(week_3.service..*)")
    public Object log(ProceedingJoinPoint p) throws Throwable {
        long start = System.nanoTime();
        try {
            return p.proceed();
        } finally {
            log.info("{} took {} µs", p.getSignature().toShortString(), (System.nanoTime() - start) / 1000);
        }
    }
}