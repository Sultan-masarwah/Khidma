package com.example.khidmatest;

public class Job {

    private String id;
    private String customerId;
    private String customerName;
    private String workerId;
    private String workerName;
    private String service;
    private double hourlyRate;
    private String status;
    private long timestamp;
    private double hoursWorked;
    private Integer rating;


    public Job() {}


    public Job(String customerId, String customerName,
               String workerId, String workerName,
               String service, double hourlyRate,
               String status, long timestamp) {

        this.customerId    = customerId;
        this.customerName  = customerName;
        this.workerId      = workerId;
        this.workerName    = workerName;
        this.service       = service;
        this.hourlyRate    = hourlyRate;
        this.status        = status;
        this.timestamp     = timestamp;
    }



    public String getId()           { return id; }
    public String getCustomerId()   { return customerId; }
    public String getCustomerName() { return customerName; }
    public String getWorkerId()     { return workerId; }
    public String getWorkerName()   { return workerName; }
    public String getService()      { return service; }
    public double getHourlyRate()   { return hourlyRate; }
    public String getStatus()       { return status; }
    public long   getTimestamp()    { return timestamp; }
    public double getHoursWorked()  { return hoursWorked; }
    public Integer getRating()      { return rating; }



    public void setId(String id)                 { this.id = id; }
    public void setStatus(String status)         { this.status = status; }
    public void setHoursWorked(double h)         { this.hoursWorked = h; }
    public void setRating(Integer rating)        { this.rating = rating; }
}