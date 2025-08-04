package it.polimi.tiw.progetto_tiw_html.controllers;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import it.polimi.tiw.progetto_tiw_html.beans.Playlist;
import it.polimi.tiw.progetto_tiw_html.beans.Song;
import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.PlaylistDAO;
import it.polimi.tiw.progetto_tiw_html.dao.SongDAO;
import org.thymeleaf.web.IWebExchange;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

@WebServlet("/GoToHomePage")
public class GoToHomePage extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private Connection connection;
	private TemplateEngine templateEngine;
	
	public void init() {
		ServletContext context = getServletContext();


		ClassLoaderTemplateResolver templateResolver = new ClassLoaderTemplateResolver();

		templateResolver.setPrefix("/templates/");
		templateResolver.setSuffix(".html");
		templateResolver.setTemplateMode(TemplateMode.HTML);
		templateResolver.setCharacterEncoding("UTF-8");

		this.templateEngine = new TemplateEngine();
		this.templateEngine.setTemplateResolver(templateResolver);
		
		try {

			String driver = context.getInitParameter("dbDriver");
			String url = context.getInitParameter("dbUrl");
			String user = context.getInitParameter("dbUser");
			String password = context.getInitParameter("dbPassword");
			
			Class.forName(driver);
			connection = DriverManager.getConnection(url , user , password);
		}catch(ClassNotFoundException e) {
			e.printStackTrace();
		}catch(SQLException e) {
			e.printStackTrace();
		}
	}
	
	public void doGet(HttpServletRequest request , HttpServletResponse response)throws ServletException,IOException{

		response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);

		HttpSession s = request.getSession(false);
		User user = (User) s.getAttribute("user");
		ArrayList<Playlist> playlists = null;
		ArrayList<Song> userSongs = null;
		String error = "";
		String error1 = "";
		String error2 = "";
		
		PlaylistDAO pDao = new PlaylistDAO(connection);
		SongDAO sDao = new SongDAO(connection);
		

		if(((String) request.getAttribute("error")) != null) 
			error = (String) request.getAttribute("error");
		else if(((String) request.getAttribute("error1")) != null) 
			error1 = (String) request.getAttribute("error1");
		else if(((String) request.getAttribute("error2")) != null) //from GoToPlaylistPage
			error2 = (String) request.getAttribute("error2");

		String errorParam = request.getParameter("errorMsg");
		String errorParam1 = request.getParameter("errorMsg1"); 
		String errorParam2 = request.getParameter("errorMsg2");
		String successParam = request.getParameter("successMsg");
		
		if(errorParam != null) error = errorParam;
		if(errorParam1 != null) error1 = errorParam1;
		if(errorParam2 != null) error2 = errorParam2;
		
		try {
			playlists = pDao.findPlaylist(user.getId());
			userSongs = sDao.getSongsByUserIdOrdered(user.getId());
		}catch(SQLException e) {
			String path = getServletContext().getContextPath() + "/GoToErrorPage";
			response.sendRedirect(path);
		}

		IWebExchange webExchange = JakartaServletWebApplication
				.buildApplication(getServletContext())
				.buildExchange(request, response);

		final WebContext ctx = new WebContext(webExchange, request.getLocale());

		String path = "HomePage";
		ctx.setVariable("playlists" , playlists);
		ctx.setVariable("userSongs" , userSongs);
		ctx.setVariable("user", user);
		ctx.setVariable("errorMsg", error);
		ctx.setVariable("errorMsg1", error1);
		ctx.setVariable("errorMsg2", error2);
		ctx.setVariable("successMsg", successParam);
		templateEngine.process(path , ctx , response.getWriter());
	}
	
	public void doPost(HttpServletRequest request , HttpServletResponse response)throws ServletException,IOException{
		doGet(request , response);
	}
	
	
	
	public void destroy() {
		try {
			if (connection != null) {
				connection.close();
			}
		} catch (SQLException e) {
			e.printStackTrace();
		}
	}
	
	
}
















