package it.polimi.tiw.progetto_tiw_html.beans;

import com.google.gson.annotations.SerializedName;

import java.sql.Date;

public class Playlist {
    @SerializedName("id")
    private int id;
    private String title;
    private Date creationDate;
    private int creatorId; // ID dell'utente che ha creato la playlist
    private boolean customOrder;
    private String sorting;// Flag per indicare se la playlist ha un ordine personalizzato

    /**
     *
     * @return the title of the PlayList
     */
    public String getTitle() {
        return title;
    }

    /**
     *
     * @return the id of the playList
     */
    public int getId() {
        return id;
    }

    /**
     *
     * @return the creation date of the PlayList
     */
    public Date getCreationDate() {
        return creationDate;
    }

    /**
     *
     * @return the ID of the creator of the playlist
     */
    public int getCreatorId() {
        return creatorId;
    }


    public void setSorting(String sorting) {
        this.sorting = sorting;
    }

    /**
     * Set the title
     * @param title is the new title
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * Set the id
     * @param id
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Set the creation date
     * @param date
     */
    public void setCreationDate(Date date) {
        this.creationDate = date;
    }

    /**
     * Set the creator ID
     * @param creatorId ID of the user who created the playlist
     */
    public void setCreatorId(int creatorId) {
        this.creatorId = creatorId;
    }

}
