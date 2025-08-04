package it.polimi.tiw.progetto_tiw_html.controllers;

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

@WebServlet("/Registration")
@MultipartConfig
public class Registration extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private Connection connection;
    private TemplateEngine templateEngine;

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

    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String username = StringEscapeUtils.escapeJava(request.getParameter("userReg"));
        String firstName = StringEscapeUtils.escapeJava(request.getParameter("firstNameReg"));
        String lastName = StringEscapeUtils.escapeJava(request.getParameter("lastNameReg"));
        String password = StringEscapeUtils.escapeJava(request.getParameter("passwordReg"));

        if (username == null || username.isEmpty() ||
                firstName == null || firstName.isEmpty() ||
                lastName == null || lastName.isEmpty() ||
                password == null || password.isEmpty()) {

            forwardToRegistration(request, response, "Missing parameters");
            return;
        }
        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());

        UserDAO userDAO = new UserDAO(connection);
        try {
            boolean result = userDAO.addUser(username, hashedPassword, firstName, lastName);

            if (result) {

                String loginPath = getServletContext().getContextPath() + "/GoToLoginPage";
                response.sendRedirect(loginPath);
            } else {

                forwardToRegistration(request, response, "Username not available");
            }
        } catch (SQLException e) {
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
        }
    }

    private void forwardToRegistration(HttpServletRequest request, HttpServletResponse response, String errorMessage) throws IOException {
        IWebExchange webExchange = JakartaServletWebApplication.buildApplication(getServletContext()).buildExchange(request, response);
        WebContext ctx = new WebContext(webExchange, request.getLocale());
        ctx.setVariable("errorMsg", errorMessage);
        templateEngine.process("Registration", ctx, response.getWriter());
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