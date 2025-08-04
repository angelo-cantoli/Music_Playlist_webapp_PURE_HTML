package it.polimi.tiw.progetto_tiw_html.controllers;

import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.PlaylistDAO;
import it.polimi.tiw.progetto_tiw_html.dao.SongDAO;
import it.polimi.tiw.progetto_tiw_html.utils.ConnectionHandler;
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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;

@WebServlet("/AddSong")
@MultipartConfig
public class AddSong extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private Connection connection;

    public void init() throws ServletException {
        try {
            connection = ConnectionHandler.getConnection(getServletContext());
        } catch (UnavailableException e) {
            throw new ServletException("Cannot get connection from context", e);
        }
    }

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");

        String playlistIdStr = StringEscapeUtils.escapeJava(request.getParameter("playlistId"));
        String[] selectedSongs = request.getParameterValues("selectedSongs");
        String error = null;
        int pId = -1;

        try {
            if (playlistIdStr == null || playlistIdStr.isEmpty()) {
                error = "Missing playlist parameter";
            } else if (selectedSongs == null || selectedSongs.length == 0) {
                error = "No songs selected";
            } else {
                pId = Integer.parseInt(playlistIdStr);

                PlaylistDAO pDao = new PlaylistDAO(connection);
                SongDAO sDao = new SongDAO(connection);

                if (!pDao.findPlayListById(pId, user.getId())) {
                    error = "PlayList doesn't exist";
                } else {
                    // Check all selected songs
                    for (String songIdStr : selectedSongs) {
                        int sId = Integer.parseInt(songIdStr);
                        if (!sDao.findSongByUser(sId, user.getId())) {
                            error = "One or more songs don't exist";
                            break;
                        } else if (pDao.findSongInPlaylist(pId, sId)) {
                            error = "One or more songs are already in this playlist";
                            break;
                        }
                    }
                }
            }
        } catch (NumberFormatException e) {
            error = "Invalid parameters";
        } catch (SQLException e) {
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
            return;
        }

        if (error != null) {
            redirectToPlaylist(response, playlistIdStr, error);
            return;
        }

        try {
            PlaylistDAO pDao = new PlaylistDAO(connection);
            boolean allSuccess = true;
            
            // Add all selected songs
            for (String songIdStr : selectedSongs) {
                int sId = Integer.parseInt(songIdStr);
                boolean result = pDao.addSong(pId, sId);
                if (!result) {
                    allSuccess = false;
                    break;
                }
            }
            
            if (allSuccess) {
                redirectToPlaylist(response, playlistIdStr, null); // Success
            } else {
                redirectToPlaylist(response, playlistIdStr, "An error occurred while adding songs, retry later");
            }
        } catch (SQLException | NumberFormatException e) {
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
        }
    }

    private void redirectToPlaylist(HttpServletResponse response, String playlistId, String errorMessage) throws IOException {
        String path = getServletContext().getContextPath() + "/GoToPlayListPage?playlistId=" + playlistId;
        if (errorMessage != null) {
            path += "&errorMsg=" + URLEncoder.encode(errorMessage, StandardCharsets.UTF_8);
        }
        response.sendRedirect(path);
    }

    public void destroy() {
        try {
            ConnectionHandler.closeConnection(connection);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}