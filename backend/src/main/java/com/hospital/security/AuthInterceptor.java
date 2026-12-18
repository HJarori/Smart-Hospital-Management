package com.hospital.security;

import com.hospital.entity.Role;
import com.hospital.exception.ForbiddenException;
import com.hospital.exception.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String SESSION_ATTR = "authSession";

    @Autowired
    private AuthTokenService authTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String header = request.getHeader("Authorization");
        AuthSession session = null;
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            session = authTokenService.parseToken(token);
        }

        if (session != null) {
            request.setAttribute(SESSION_ATTR, session);
        }

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole != null) {
            if (session == null) {
                throw new UnauthorizedException("Authentication required. Please login.");
            }
            Role currentRole = session.getRole();
            boolean allowed = Arrays.asList(requireRole.value()).contains(currentRole);
            if (!allowed) {
                throw new ForbiddenException("Access denied for role: " + currentRole.name());
            }
        }

        return true;
    }
}
