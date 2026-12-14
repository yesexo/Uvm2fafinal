package com.miempresa.uvmseguro;

public class ReportItem {
    private String ticketId;
    private String category;
    private String subcategory;
    private String details;
    private String location;
    private String photoName;
    private String date;
    private String status;
    private String userEmail;

    public ReportItem(String ticketId, String category, String subcategory, String details,
                      String location, String photoName, String date, String status, String userEmail) {
        this.ticketId = ticketId;
        this.category = category;
        this.subcategory = subcategory;
        this.details = details;
        this.location = location;
        this.photoName = photoName;
        this.date = date;
        this.status = status;
        this.userEmail = userEmail;
    }

    public String getTicketId() { return ticketId; }
    public String getCategory() { return category; }
    public String getSubcategory() { return subcategory; }
    public String getDetails() { return details; }
    public String getLocation() { return location; }
    public String getPhotoName() { return photoName; }
    public String getDate() { return date; }
    public String getStatus() { return status; }
    public String getUserEmail() { return userEmail; }
}
