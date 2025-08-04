package it.polimi.tiw.progetto_tiw_html.controllers;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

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

@WebServlet("/GoToPlayListPage")
public class GoToPlaylistPage extends HttpServlet{

	private static final long serialVersionUID = 1L;
	private Connection connection;
	private TemplateEngine templateEngine;
	private static final int PAGE_SIZE = 5; // Songs per page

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
			connection = DriverManager.getConnection(url, user, password);
		} catch(ClassNotFoundException e) {
			e.printStackTrace();
		} catch(SQLException e) {
			e.printStackTrace();
		}
	}

	public void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

		response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
		response.setHeader("Pragma", "no-cache");
		response.setDateHeader("Expires", 0);
		
		String playlistId = request.getParameter("playlistId");
		String pageParam = request.getParameter("page");
		String error = "";
		String error1 = "";
		int id = -1;
		int currentPage = 0;

		HttpSession s = request.getSession(false);
		User user = (User) s.getAttribute("user");

		if(playlistId == null || playlistId.isEmpty())
			error += "Playlist not defined;";

		if(pageParam != null && !pageParam.isEmpty()) {
			try {
				currentPage = Integer.parseInt(pageParam);
				if(currentPage < 0) currentPage = 0;
			} catch(NumberFormatException e) {
				currentPage = 0;
			}
		}

		if(error.equals("")) {

			PlaylistDAO pDao = new PlaylistDAO(connection);

			try {
				id = Integer.parseInt(playlistId);

				if(!pDao.findPlayListById(id, user.getId())) {
					error += "Playlist doesn't exist or you don't have access.";
				}
			} catch(NumberFormatException e) {
				error += "Playlist ID is not a valid number;";
			} catch(SQLException e) {
				error += "Impossible to communicate with the database;";
			}
		}

		if(!error.equals("")){
			request.setAttribute("errorMsg2", error);
			String path = "/GoToHomePage";

			RequestDispatcher dispatcher = getServletContext().getRequestDispatcher(path);
			dispatcher.forward(request,response);
			return;
		}

		if(request.getAttribute("error") != null) {
			error += (String) request.getAttribute("error");
		}

		else if(request.getAttribute("error2") != null) {
			error1 += (String) request.getAttribute("error2");
		}

		SongDAO sDao = new SongDAO(connection);

		PlaylistDAO pDao = new PlaylistDAO(connection);

		try {

			ArrayList<Song> allSongsInPlaylist = sDao.getSongTitleAndImg(id);
			ArrayList<Song> songsNotInPlaylist = sDao.getSongsNotInPlaylist(id, user.getId());
			Playlist playlist = pDao.getPlaylistDetailsById(id, user.getId());

			int totalSongs = allSongsInPlaylist.size();
			int startIndex = currentPage * PAGE_SIZE;
			int endIndex = Math.min(startIndex + PAGE_SIZE, totalSongs);

			List<Song> paginatedSongs;
			if (startIndex < totalSongs) {
				paginatedSongs = allSongsInPlaylist.subList(startIndex, endIndex);
			} else {
				paginatedSongs = new ArrayList<>();

				if (totalSongs > 0) {
					int lastPage = (totalSongs - 1) / PAGE_SIZE;
					response.sendRedirect(request.getContextPath() +
							"/GoToPlayListPage?playlistId=" + id + "&page=" + lastPage);
					return;
				}
			}

			final IWebExchange webExchange = JakartaServletWebApplication.buildApplication(getServletContext())
					.buildExchange(request, response);
			WebContext ctx = new WebContext(webExchange, request.getLocale());

			ctx.setVariable("user", user);
			ctx.setVariable("playlist", playlist);
			ctx.setVariable("songsInPlaylist", paginatedSongs);
			ctx.setVariable("songsNotInPlaylist", songsNotInPlaylist);
			ctx.setVariable("errorMsg", error);
			ctx.setVariable("errorMsg1", error1);

			ctx.setVariable("currentPage", currentPage);
			ctx.setVariable("hasNextPage", endIndex < totalSongs);
			ctx.setVariable("hasPrevPage", currentPage > 0);

			templateEngine.process("PlaylistPage", ctx, response.getWriter());

		} catch(SQLException e) {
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