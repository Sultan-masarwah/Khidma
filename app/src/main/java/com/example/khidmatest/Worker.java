package com.example.khidmatest;

public class Worker {

    private String name        = "";
    private String service     = "";
    private String description = "";
    private String governorate = "";
    private String userId      = "";
    private double rating      = 0;
    private double hourlyRate  = 0;

    // Required empty constructor for Firestore
    public Worker() {}

    public Worker(String name, String service, String description,
                  double rating, double hourlyRate, String userId,
                  String governorate) {
        this.name        = name;
        this.service     = service;
        this.description = description;
        this.rating      = rating;
        this.hourlyRate  = hourlyRate;
        this.userId      = userId;
        this.governorate = governorate;
    }

    public String getName()        { return name        == null ? "" : name; }
    public String getService()     { return service     == null ? "" : service; }
    public String getDescription() { return description == null ? "" : description; }
    public String getGovernorate() { return governorate == null ? "" : governorate; }
    public String getUserId()      { return userId      == null ? "" : userId; }
    public double getRating()      { return rating; }
    public double getHourlyRate()  { return hourlyRate; }

    public void setName(String name)               { this.name        = name; }
    public void setService(String service)         { this.service     = service; }
    public void setDescription(String description) { this.description = description; }
    public void setGovernorate(String governorate) { this.governorate = governorate; }
    public void setUserId(String userId)           { this.userId      = userId; }
    public void setRating(double rating)           { this.rating      = rating; }
    public void setHourlyRate(double hourlyRate)   { this.hourlyRate  = hourlyRate; }
}