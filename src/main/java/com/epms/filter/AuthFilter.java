package com.epms.filter;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;
import com.epms.util.CsrfToken;
/** Blocks requests that do not have an authenticated session. */
@WebFilter("/*")
public class AuthFilter implements Filter {
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI().substring(request.getContextPath().length());
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        if (path.equals("/health") || path.startsWith("/assets/")) { chain.doFilter(req, res); return; }
        HttpSession session = request.getSession(path.equals("/login"));
        boolean loginPath = path.equals("/login");
        if (!loginPath && (session == null || session.getAttribute("user") == null)) {
            response.sendRedirect(request.getContextPath() + "/login"); return;
        }
        if (session != null) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            if (session.getAttribute(CsrfToken.SESSION_ATTRIBUTE) == null) {
                session.setAttribute(CsrfToken.SESSION_ATTRIBUTE, CsrfToken.generate());
            }
        }
        if ("POST".equalsIgnoreCase(request.getMethod())) {
            String expected = session == null ? null : (String) session.getAttribute(CsrfToken.SESSION_ATTRIBUTE);
            if (!CsrfToken.matches(expected, request.getParameter(CsrfToken.SESSION_ATTRIBUTE))) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
