package com.example.khidmatest;

public class AppNotification {

    private String id;
    private String userId;   // recipient
    private String message;
    private boolean read;
    private long timestamp;

    // Required for Firestore
    public AppNotification() {}

    public AppNotification(String userId, String message, long timestamp) {
        this.userId    = userId;
        this.message   = message;
        this.read      = false;
        this.timestamp = timestamp;
    }

    public String getId()        { return id; }
    public String getUserId()    { return userId; }
    public String getMessage()   { return message; }
    public boolean isRead()      { return read; }
    public long getTimestamp()   { return timestamp; }

    public void setId(String id)          { this.id = id; }
    public void setUserId(String userId)  { this.userId = userId; }
    public void setMessage(String msg)    { this.message = msg; }
    public void setRead(boolean read)     { this.read = read; }
    public void setTimestamp(long ts)     { this.timestamp = ts; }
}