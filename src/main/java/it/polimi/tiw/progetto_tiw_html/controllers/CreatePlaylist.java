package it.polimi.tiw.progetto_tiw_html.controllers;

import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.PlaylistDAO;
import it.polimi.tiw.progetto_tiw_html.dao.SongDAO;
import it.polimi.tiw.progetto_tiw_html.utils.ConnectionHandler;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.UnavailableException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.lang.StringEscapeUtils;

import java.io.IOException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;

@WebServlet("/CreatePlaylist")
@MultipartConfig
public class CreatePlaylist extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private Connection connection;

    public void init() throws ServletException {
        ServletContext context = getServletContext();
        try {
            connection = ConnectionHandler.getConnection(context);
        } catch (UnavailableException e) {
            throw new ServletException("Cannot get connection from context", e);
        }
    }

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");

        String title = StringEscapeUtils.escapeJava(request.getParameter("title"));
        Date creationDate = new Date(System.currentTimeMillis());

        if (title == null || title.trim().isEmpty()) {
            redirectToHome(response, "Title is empty");
            return;
        }
        if (title.length() > 45) {
            redirectToHome(response, "Title is too long");
            return;
        }

        String[] selectedSongIds = request.getParameterValues("selectedSongs");

        PlaylistDAO pDao = new PlaylistDAO(connection);
        SongDAO sDao = new SongDAO(connection);
        
        try {
            connection.setAutoCommit(false);

            int playlistId = pDao.createPlaylist(title, creationDate, user.getId());

            if (playlistId >= 0) {

                if (selectedSongIds != null && selectedSongIds.length > 0) {
                    for (String songIdStr : selectedSongIds) {
                        try {
                            int songId = Integer.parseInt(songIdStr);

                            if (sDao.findSongByUser(songId, user.getId())) {
                                pDao.addSong(playlistId, songId);
                            }
                        } catch (NumberFormatException e) {
                            continue;
                        }
                    }
                }
                connection.commit();
                redirectToHome(response, null); // Success
            } else {
                connection.rollback();
                redirectToHome(response, "Playlist name already used or creation failed.");
            }
        } catch (SQLException e) {
            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                // Log rollback exception
            }
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
        } finally {
            try {
                connection.setAutoCommit(true);
            } catch (SQLException e) {
                // Log the exception
            }
        }
    }

    private void redirectToHome(HttpServletResponse response, String errorMessage) throws IOException {
        String path = getServletContext().getContextPath() + "/GoToHomePage";
        if (errorMessage != null) {
            path += "?errorMsg=" + java.net.URLEncoder.encode(errorMessage, "UTF-8");
        }
        response.sendRedirect(path);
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