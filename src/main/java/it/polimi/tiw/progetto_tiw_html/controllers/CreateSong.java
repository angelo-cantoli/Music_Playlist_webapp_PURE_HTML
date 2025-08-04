package it.polimi.tiw.progetto_tiw_html.controllers;

import it.polimi.tiw.progetto_tiw_html.beans.Song;
import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.SongDAO;
import it.polimi.tiw.progetto_tiw_html.utils.ConnectionHandler;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.UnavailableException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import org.apache.commons.lang.StringEscapeUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Calendar;

@WebServlet("/CreateSong")
@MultipartConfig
public class CreateSong extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private Connection connection = null;
    private String imageFolderPath = "";
    private String mp3FolderPath = "";

    public void init() throws ServletException {
        ServletContext context = getServletContext();
        try {
            connection = ConnectionHandler.getConnection(context);
        } catch (UnavailableException e) {
            throw new ServletException("Cannot get connection from context", e);
        }

        imageFolderPath = context.getInitParameter("image.location");
        mp3FolderPath = context.getInitParameter("mp3.location");

        if (imageFolderPath == null || mp3FolderPath == null || imageFolderPath.isEmpty() || mp3FolderPath.isEmpty()) {
            throw new ServletException("File paths for images or songs are not configured in web.xml. Ensure they end with a file separator.");
        }
    }

    private void redirectToHome(HttpServletResponse response, String message, boolean isError) throws IOException {
        String path = getServletContext().getContextPath() + "/GoToHomePage";
        if (message != null) {

            String param = isError ? "errorMsg1" : "successMsg";
            path += "?" + param + "=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
        }
        response.sendRedirect(path);
    }

    private static String calculateFileHash(InputStream inputStream) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] byteArray = new byte[1024];
        int bytesCount;
        while ((bytesCount = inputStream.read(byteArray)) != -1) {
            digest.update(byteArray, 0, bytesCount);
        }
        byte[] bytes = digest.digest();
        StringBuilder sb = new StringBuilder();
        for (byte aByte : bytes) {
            sb.append(Integer.toString((aByte & 0xff) + 0x100, 16).substring(1));
        }
        return sb.toString();
    }

    public void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = (User) session.getAttribute("user");

        String songTitle = StringEscapeUtils.escapeJava(request.getParameter("title"));
        String genre = StringEscapeUtils.escapeJava(request.getParameter("genre"));
        String albumTitle = StringEscapeUtils.escapeJava(request.getParameter("albumTitle"));
        String artist = StringEscapeUtils.escapeJava(request.getParameter("artist"));
        String publicationYearStr = request.getParameter("publicationYear");

        Part albumImgPart = request.getPart("imgFile");
        Part songFilePart = request.getPart("songFile");

        StringBuilder error = new StringBuilder();
        int publicationYear = 0;

        if (songTitle == null || songTitle.trim().isEmpty()) error.append("Song title is required; ");
        if (genre == null || genre.trim().isEmpty()) error.append("Genre is required; ");
        if (artist == null || artist.trim().isEmpty()) error.append("Artist is required; ");
        if (publicationYearStr == null || publicationYearStr.trim().isEmpty()) error.append("Publication year is required; ");
        if (songFilePart == null || songFilePart.getSize() == 0) error.append("Music file is mandatory; ");

        try {
            publicationYear = Integer.parseInt(publicationYearStr);
            if (publicationYear > Calendar.getInstance().get(Calendar.YEAR) || publicationYear < 1000) {
                error.append("Invalid publication year; ");
            }
        } catch (NumberFormatException e) {
            error.append("Publication year must be a number; ");
        }

        // --- File and Database Logic ---
        String dbImageFileName = null;
        String diskImageFileDestPath = null;
        boolean newImageUploaded = false;
        SongDAO songDAO = new SongDAO(connection);

        if (albumTitle != null && !albumTitle.trim().isEmpty() && (albumImgPart == null || albumImgPart.getSize() == 0)) {
            error.append("Album image is required when specifying a new album title; ");
        }

        if (albumImgPart != null && albumImgPart.getSize() > 0) {
            String originalFileName = Paths.get(albumImgPart.getSubmittedFileName()).getFileName().toString();
            originalFileName = originalFileName.replaceAll("[^a-zA-Z0-9._-]", "_");
            dbImageFileName = user.getId() + "_" + System.currentTimeMillis() + "_img_" + originalFileName;
            diskImageFileDestPath = imageFolderPath + dbImageFileName;
            newImageUploaded = true;
        }

        String dbSongFileName = null;
        String diskSongFileDestPath = null;
        String audioFileHash = null;

        if (songFilePart != null && songFilePart.getSize() > 0) {
            try (InputStream is = songFilePart.getInputStream()) {
                audioFileHash = calculateFileHash(is);
            } catch (NoSuchAlgorithmException e) {
                error.append("Could not calculate file hash; ");
            }
            String originalFileName = Paths.get(songFilePart.getSubmittedFileName()).getFileName().toString();
            originalFileName = originalFileName.replaceAll("[^a-zA-Z0-9._-]", "_");
            dbSongFileName = user.getId() + "_" + System.currentTimeMillis() + "_song_" + originalFileName;
            diskSongFileDestPath = mp3FolderPath + dbSongFileName;
        }

        if (error.length() > 0) {
            redirectToHome(response, error.toString().trim(), true);
            return;
        }

        try {
            Song existingSong = songDAO.getSongByAudioHashAndUser(audioFileHash, user.getId());
            if (existingSong != null) {
                redirectToHome(response, "Error: This exact song (audio content and all details) already exists in your library.", true);
                return;
            }
        } catch (SQLException e) {
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
            return;
        }

        File savedImageFileOnDisk = null;
        File savedSongFileOnDisk = null;
        try {
            if (newImageUploaded) {
                savedImageFileOnDisk = new File(diskImageFileDestPath);
                try (InputStream fileContent = albumImgPart.getInputStream()) {
                    Files.copy(fileContent, savedImageFileOnDisk.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            savedSongFileOnDisk = new File(diskSongFileDestPath);
            try (InputStream fileContent = songFilePart.getInputStream()) {
                Files.copy(fileContent, savedSongFileOnDisk.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            if (newImageUploaded && savedImageFileOnDisk != null && savedImageFileOnDisk.exists()) savedImageFileOnDisk.delete();
            if (savedSongFileOnDisk != null && savedSongFileOnDisk.exists()) savedSongFileOnDisk.delete();
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
            return;
        }

        try {
            String finalAlbumTitleForDB = (albumTitle == null || albumTitle.trim().isEmpty()) ? "Unknown Album" : albumTitle.trim();
            boolean result = songDAO.createSongAndAlbum(user.getId(), songTitle.trim(), genre, finalAlbumTitleForDB,
                    artist.trim(), publicationYear, dbImageFileName, dbSongFileName, audioFileHash);

            if (result) {
                redirectToHome(response, "Song created successfully!", false);
            } else {
                if (newImageUploaded && savedImageFileOnDisk != null) savedImageFileOnDisk.delete();
                if (savedSongFileOnDisk != null) savedSongFileOnDisk.delete();
                redirectToHome(response, "Impossible to upload file data to the database, try later.", true);
            }
        } catch (SQLException e) {
            if (newImageUploaded && savedImageFileOnDisk != null) savedImageFileOnDisk.delete();
            if (savedSongFileOnDisk != null) savedSongFileOnDisk.delete();
            String path = getServletContext().getContextPath() + "/GoToErrorPage";
            response.sendRedirect(path);
        }
    }

    public void destroy() {
        try {
            ConnectionHandler.closeConnection(connection);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}