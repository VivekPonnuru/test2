package com.progressrail.lts.events.ms.config;

import org.apache.commons.lang3.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.AUTHORIZATION;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.BEARER;

public class BearerTokenInterceptor implements HandlerInterceptor {

    private BearerTokenWrapper tokenWrapper;

    public BearerTokenInterceptor(BearerTokenWrapper tokenWrapper) {
        this.tokenWrapper = tokenWrapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response, Object handler) {
        final String authHeader = request.getHeader(AUTHORIZATION);
        if (StringUtils.isNotBlank(authHeader) && authHeader.startsWith(BEARER)) {
            String token = authHeader.substring(BEARER.length());
            if (StringUtils.isBlank(tokenWrapper.getToken()) || !StringUtils.equals(token, tokenWrapper.getToken())) {
                tokenWrapper.setToken(token);
            }
        }

        return true;
    }
}