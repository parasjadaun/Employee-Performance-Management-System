package com.epms.filter;
import com.epms.model.User;
import javax.servlet.*;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.*;
import java.io.IOException;
/** Provides role checks for protected URL areas. */
@WebFilter(urlPatterns = {"/admin/*", "/team/*", "/employee/*", "/reports", "/reports.csv"})
public class RoleFilter implements Filter {
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        User user = (User) request.getSession().getAttribute("user");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String area = path.equals("/reports") || path.equals("/reports.csv")
                ? "REPORTS" : path.split("/")[1].toUpperCase();
        if ("TEAM".equals(area)) {
            area = "MANAGER";
        }
        boolean reportAccess = "REPORTS".equals(area) && user != null
                && ("ADMIN".equals(user.getRole()) || "MANAGER".equals(user.getRole()));
        if (user != null && (user.getRole().equals(area) || user.getRole().equals("ADMIN") || reportAccess)) { chain.doFilter(req, res); }
        else { ((HttpServletResponse) res).sendError(HttpServletResponse.SC_FORBIDDEN); }
    }
}
