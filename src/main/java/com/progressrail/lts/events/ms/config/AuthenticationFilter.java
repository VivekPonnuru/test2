package com.progressrail.lts.events.ms.config;

import com.auth0.jwt.exceptions.TokenExpiredException;
import com.progressrail.lts.events.ms.support.TokenValidationSupport;
import org.apache.commons.lang3.StringUtils;
import org.apache.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.regex.Pattern;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Component
public class AuthenticationFilter extends OncePerRequestFilter {

    @Value(value = "${aws.cognito.awsRegion}")
    private String awsRegion;

    @Value(value = "${aws.cognito.userPoolId}")
    private String userPoolId;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        if (request.getMethod().equalsIgnoreCase("OPTIONS")) {
            response.setStatus(HttpServletResponse.SC_OK);
        } else {
            String authHeader = request.getHeader(AUTHORIZATION);
            String token = null;
            if (StringUtils.isNotBlank(authHeader) && authHeader.startsWith(BEARER)) {
                token = authHeader.substring(BEARER.length());
            }
            if (StringUtils.isBlank(token)) {
                response.sendError(HttpStatus.SC_UNAUTHORIZED, TOKEN_NOT_PASSED);
                return;
            }
            try {
                TokenValidationSupport.verifyToken(token, awsRegion, userPoolId);
            } catch (TokenExpiredException ex) {
                response.sendError(HttpStatus.SC_UNAUTHORIZED, TOKEN_EXPIRED);
                return;
            } catch (Exception e) {
                response.sendError(HttpStatus.SC_UNAUTHORIZED, TOKEN_INVALID);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) throws ServletException
    {
        String path = request.getRequestURI();
        Pattern noAuthPattern = Pattern.compile(NO_AUTH_ENDPOINT, Pattern.CASE_INSENSITIVE);

        return noAuthPattern.matcher(path).find();
    }
}
