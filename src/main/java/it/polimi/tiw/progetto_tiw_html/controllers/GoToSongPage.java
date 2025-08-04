package it.polimi.tiw.progetto_tiw_html.controllers;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import jakarta.servlet.RequestDispatcher;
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

@WebServlet("/GoToSongPage")
public class GoToSongPage extends HttpServlet{

	private static final long serialVersionUID = 1L;
	private Connection connection;
	private TemplateEngine templateEngine;
	
	public void init() {
		ServletContext context = getServletContext();

		ClassLoaderTemplateResolver templateResolver = new ClassLoaderTemplateResolver();

		templateResolver.setPrefix("/templates/"); // I file HTML vanno in: src/main/resources/templates/
		templateResolver.setSuffix(".html");
		templateResolver.setTemplateMode(TemplateMode.HTML);
		templateResolver.setCharacterEncoding("UTF-8"); // Buona pratica aggiungere la codifica

		this.templateEngine = new TemplateEngine();
		this.templateEngine.setTemplateResolver(templateResolver);
		
		try {
			
			//Initializing the connection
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
		// Set cache control headers to prevent browser caching
		response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
		
		//Take the song id
		String songId = request.getParameter("songId");
		String playlistId = request.getParameter("playlistId");
		String section = request.getParameter("section");
		String error = "";
		int sId = -1;
		int pId = -1;
		int block = -1;
		
		// The LoginChecker filter already validates the session, so we can safely get the user
		HttpSession s = request.getSession(false);
		User user = (User) s.getAttribute("user");
		
		//Check if songId is valid
		if(songId.isEmpty() || songId == null)
			error += "Song not defined;";
		//Check if playlistId is valid
		if(playlistId.isBlank() || playlistId == null)
			error += "Playlist not defined;";
		
		//Check the follow only if the id is valid
		if(error.equals("")) { 
			try {
				//Create DAO to check if the song id and the playList id belong to the user
				SongDAO sDao = new SongDAO(connection);
				PlaylistDAO pDao = new PlaylistDAO(connection);
				
				//Check if the songId and the playlistId are numbers
				sId = Integer.parseInt(songId);
				pId = Integer.parseInt(playlistId);
				
				//set block only if section is valid -> otherwise the next controller know what to do 
				if(section != null && !section.isEmpty())
					block = Integer.parseInt(section);
				
				//Check if the player has this song --> Check if the song exists
				if(!sDao.findSongByUser(sId, user.getId())) {
					error += "Song doesn't exist";
				}
				//Check if the player has this playList
				if(!pDao.findPlayListById(pId, user.getId())) {
					error += "Playlist doesn't exist;";
				}
			}catch(NumberFormatException e) {
				error += "Request with bad format;";
			}catch(SQLException e) {
				error += "Impossible comunicate with the data base;";
			}
		}
		
		//if an error occurred
		if(!error.equals("")){
			request.setAttribute("errorMsg", error);
			String path = "/GoToPlayListPage";

			RequestDispatcher dispatcher = getServletContext().getRequestDispatcher(path);
			dispatcher.forward(request,response);
			return;
		}
		
		//User can be here 
		
		//To take song and playList details 
		SongDAO sDao = new SongDAO(connection);//I can use the same sDao used before
		PlaylistDAO pDao = new PlaylistDAO(connection);
		
		try {
			Song song = sDao.getSongDetails(sId);
			Playlist playlist = new Playlist();
			playlist.setId(pId);
			playlist.setTitle(pDao.findPlayListTitleById(pId));

			// 1. Crea l'IWebExchange per l'ambiente Jakarta
			IWebExchange webExchange = JakartaServletWebApplication
					.buildApplication(getServletContext())
					.buildExchange(request, response);

			// 2. Crea il WebContext usando l'IWebExchange
			final WebContext ctx = new WebContext(webExchange, request.getLocale());

			// 3. Imposta le variabili del contesto (questa parte non cambia)
			ctx.setVariable("song", song);
			ctx.setVariable("playlist", playlist);
			ctx.setVariable("block", block);

			// 4. Usa il nome logico del template, senza percorso o estensione
			String path = "SongPage";

			// 5. Processa il template (questa parte non cambia)
			templateEngine.process(path, ctx, response.getWriter());
			
		}catch(SQLException e) {
			e.printStackTrace();
			String path = getServletContext().getContextPath() + "/GoToErrorPage";
			response.sendRedirect(path);
		}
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
