package com.progressrail.lts.events.ms.config;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class EventsLogAOPConfig {

    @Around("execution (* com.progressrail.lts.events.ms.crud.service.*..*(..))")
    public Object logAroundMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();

        log.info("EventsServiceLogAOP || {} method START || {} class", methodName, className);

        Object response = joinPoint.proceed();

        long endTime = System.currentTimeMillis();

        log.info("EventsServiceLogAOP || {} method END || {} class", methodName, className);

        log.info("Total time taken for method: {} execution is {} seconds", methodName, (endTime-startTime)/1000);

        return response;
    }
}
