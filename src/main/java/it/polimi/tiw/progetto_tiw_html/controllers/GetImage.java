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

@WebServlet("/GetImage/*")
public class GetImage extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private String imageFolderPath;

    public void init() throws ServletException {
        ServletContext context = getServletContext();
        imageFolderPath = context.getInitParameter("image.location");
        if (imageFolderPath == null || imageFolderPath.isEmpty()) {
            throw new ServletException("Image folder path not configured in web.xml");
        }
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String requestedFile = request.getPathInfo();

        if (requestedFile == null || requestedFile.equals("/")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Missing file name.");
            return;
        }

        if (requestedFile.contains("..")) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid file path.");
            return;
        }

        Path filePath = Paths.get(imageFolderPath, requestedFile.substring(1)); // Use substring(1) to remove leading '/'
        File file = filePath.toFile();

        if (file.exists() && !file.isDirectory()) {

            String contentType = getServletContext().getMimeType(file.getName());
            if (contentType == null) {
                contentType = "application/octet-stream";
            }
            response.setContentType(contentType);
            response.setContentLength((int) file.length());
            response.setHeader("Content-Disposition", "inline; filename=\"" + file.getName() + "\"");
            Files.copy(filePath, response.getOutputStream());
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Image file not found.");
        }
    }
}