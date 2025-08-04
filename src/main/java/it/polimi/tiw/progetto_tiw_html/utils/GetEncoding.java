package it.polimi.tiw.progetto_tiw_html.utils;

import it.polimi.tiw.progetto_tiw_html.beans.User;
import it.polimi.tiw.progetto_tiw_html.dao.SongDAO;
import jakarta.servlet.ServletContext;
import org.apache.commons.io.FileUtils;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Base64;

public class GetEncoding {

    /**
     * Static method that take from the local storage the image and encode it into a base64 string
     * @param fileName is the name of the image file
     * @param context is the context
     * @param connection is a connection with the data base
     * @param user is the user who is doing the request
     * @return a string containing the base64 encoding of the image
     * @throws IOException
     */
    public static String getImageEncoding(String fileName , ServletContext context , Connection connection , User user) throws IOException {

        String folderPath = context.getInitParameter("albumImgPath");
        SongDAO sDao = new SongDAO(connection);

        try {
            if(!sDao.findImageByUser(fileName, user.getId())) {
                return null;
            }
        }catch(SQLException e) {
            return null;
        }

        File file = new File(folderPath, fileName);

        if (!file.exists() || file.isDirectory()) {
            return null;
        }

        byte[] fileContent = FileUtils.readFileToByteArray(file);

        String encodedString = Base64.getEncoder().encodeToString(fileContent);

        encodedString = "data:" + context.getMimeType(fileName) + ";base64," + encodedString ;

        return encodedString;
    }

    /**
     * Static method that take from the local storage the song and encode it into a base64 string
     * @param fileName is the name of the song file
     * @param context is the context
     * @param connection is a connection with the data base
     * @param user is the user who is doing the request
     * @return a string containing the base64 encoding of the image
     * @throws IOException
     */
    public static String getSongEncoding(String fileName , ServletContext context , Connection connection , User user) throws IOException {

        String folderPath = context.getInitParameter("songFilePath");
        SongDAO sDao = new SongDAO(connection);

        try {
            if(!sDao.findSongByUserId(fileName, user.getId())){
                return null;
            }
        }catch(SQLException e) {
            return null;
        }

        File file = new File(folderPath, fileName);

        if (!file.exists() || file.isDirectory()) {
            return null;
        }

        byte[] fileContent = FileUtils.readFileToByteArray(file);

        String encodedString = Base64.getEncoder().encodeToString(fileContent);

        encodedString = "data:" + context.getMimeType(fileName) + ";base64," + encodedString ;

        return encodedString;
    }
}
