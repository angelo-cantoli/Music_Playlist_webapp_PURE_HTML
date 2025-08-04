package it.polimi.tiw.progetto_tiw_html.filters;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

public class LoginChecker implements Filter {


    public void init(FilterConfig fConfig) throws ServletException {
        // TODO Auto-generated method stub
    }

    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException
    {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        res.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);

        HttpSession s = req.getSession(false);
        if (s == null || s.getAttribute("user") == null) {
            String loginPath = req.getServletContext().getContextPath() + "/GoToLoginPage";
            res.sendRedirect(loginPath);
            return;
        }

        chain.doFilter(request, response);
    }

    public void destroy() {
        // TODO Auto-generated method stub
    }

}