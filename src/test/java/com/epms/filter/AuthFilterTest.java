package com.epms.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.epms.util.CsrfToken;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import javax.servlet.FilterChain;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

/** Verifies that state-changing requests require the session CSRF token. */
class AuthFilterTest {
    @Test
    void rejectsPostWithoutValidCsrfToken() throws Exception {
        FilterResult result = invokeFilter(false);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, result.errorCode());
        assertFalse(result.chainCalled());
    }

    @Test
    void allowsPostWithMatchingSessionToken() throws Exception {
        FilterResult result = invokeFilter(true);

        assertEquals(0, result.errorCode());
        assertTrue(result.chainCalled());
    }

    private FilterResult invokeFilter(boolean includeValidToken) throws Exception {
        String token = CsrfToken.generate();
        String suppliedToken = includeValidToken ? token : "invalid-token";
        Map<String, Object> attributes = new HashMap<>();
        attributes.put("user", new Object());
        attributes.put(CsrfToken.SESSION_ATTRIBUTE, token);
        HttpSession session = (HttpSession) java.lang.reflect.Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(), new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    if ("getAttribute".equals(method.getName())) return attributes.get(args[0]);
                    if ("setAttribute".equals(method.getName())) {
                        attributes.put((String) args[0], args[1]);
                        return null;
                    }
                    return null;
                });
        HttpServletRequest request = (HttpServletRequest) java.lang.reflect.Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(), new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getRequestURI" -> "/admin/employees";
                    case "getContextPath" -> "";
                    case "getMethod" -> "POST";
                    case "getSession" -> session;
                    case "getParameter" -> CsrfToken.SESSION_ATTRIBUTE.equals(args[0]) ? suppliedToken : null;
                    default -> null;
                });
        AtomicInteger errorCode = new AtomicInteger();
        HttpServletResponse response = (HttpServletResponse) java.lang.reflect.Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(), new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> {
                    if ("sendError".equals(method.getName())) {
                        errorCode.set((Integer) args[0]);
                    }
                    return null;
                });
        AtomicBoolean chainCalled = new AtomicBoolean();
        FilterChain chain = (ServletRequest req, ServletResponse res) -> chainCalled.set(true);

        new AuthFilter().doFilter(request, response, chain);
        return new FilterResult(errorCode.get(), chainCalled.get());
    }

    private record FilterResult(int errorCode, boolean chainCalled) {
    }
}
