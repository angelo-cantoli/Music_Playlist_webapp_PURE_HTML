package it.polimi.tiw.progetto_tiw_html.controllers;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@WebServlet("/GetSong/*")
public class GetSong extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private String mp3FolderPath;

    public void init() throws ServletException {
        ServletContext context = getServletContext();
        mp3FolderPath = context.getInitParameter("mp3.location");
        if (mp3FolderPath == null || mp3FolderPath.isEmpty()) {
            throw new ServletException("MP3 folder path not configured in web.xml");
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String requestedFile = request.getPathInfo();

        if (requestedFile == null || requestedFile.equals("/") || requestedFile.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing file name.");
            return;
        }

        if (requestedFile.contains("..")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid file path.");
            return;
        }

        Path filePath = Paths.get(mp3FolderPath, requestedFile.substring(1));
        File file = filePath.toFile();

        if (file.exists() && !file.isDirectory()) {
            response.setContentType("audio/mpeg");
            response.setContentLength((int) file.length());
            response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
            Files.copy(filePath, response.getOutputStream());
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Song file not found.");
        }
    }
}