package it.polimi.tiw.progetto_tiw_html.controllers;

import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.UserDAO;
import it.polimi.tiw.progetto_tiw_html.utils.ConnectionHandler;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.UnavailableException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang.StringEscapeUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;
import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet("/CheckLogin")
@MultipartConfig
public class CheckLogin extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private Connection connection;
    private TemplateEngine templateEngine;

    public CheckLogin() {
        super();
    }

    public void init() throws ServletException {
        ServletContext context = getServletContext();

        try {
            connection = ConnectionHandler.getConnection(context);
        } catch (UnavailableException e) {
            throw new ServletException("Cannot get connection from context", e);
        }

        ClassLoaderTemplateResolver templateResolver = new ClassLoaderTemplateResolver();
        templateResolver.setPrefix("/templates/");
        templateResolver.setSuffix(".html");
        templateResolver.setTemplateMode(TemplateMode.HTML);
        templateResolver.setCharacterEncoding("UTF-8");
        this.templateEngine = new TemplateEngine();
        this.templateEngine.setTemplateResolver(templateResolver);
    }

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String userName = StringEscapeUtils.escapeJava(request.getParameter("user"));
        String password = StringEscapeUtils.escapeJava(request.getParameter("password"));

        if (userName == null || password == null || userName.isEmpty() || password.isEmpty()) {
            forwardToLogin(request, response, "Username and password are required");
            return;
        }

        UserDAO userDao = new UserDAO(connection);
        User user;

        try {
            user = userDao.checkAuthentication(userName, password);
            if (user != null) {
                request.getSession().setAttribute("user", user);
                String path = getServletContext().getContextPath() + "/GoToHomePage";
                response.sendRedirect(path);
            } else {
                forwardToLogin(request, response, "Username and/or password are incorrect");
            }
        } catch (SQLException e) {
            try {
                String path = getServletContext().getContextPath() + "/GoToErrorPage";
                response.sendRedirect(path);
            } catch (Exception redirectException) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Internal server error, retry later");
            }
        }
    }

    private void forwardToLogin(HttpServletRequest request, HttpServletResponse response, String errorMessage) throws IOException {
        IWebExchange webExchange = JakartaServletWebApplication.buildApplication(getServletContext()).buildExchange(request, response);
        WebContext ctx = new WebContext(webExchange, request.getLocale());
        ctx.setVariable("errorMsg", errorMessage);
        templateEngine.process("Login", ctx, response.getWriter());
    }

    public void destroy() {
        try {
            if (connection != null && !connection.isClosed()) {
                ConnectionHandler.closeConnection(connection);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}