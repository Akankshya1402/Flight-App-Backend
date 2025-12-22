package com.flightapp.bookingservice.messaging;

import java.time.LocalDateTime;

public class EmailMessage {

    private String to;
    private String subject;
    private String body;
    private String eventType;      // BOOKED / CANCELLED
    private LocalDateTime createdAt;

    public EmailMessage() {
    }

    // ✅ ADD THIS (FIXES MAVEN + TESTS)
    public EmailMessage(String to, String subject, String body) {
        this.to = to;
        this.subject = subject;
        this.body = body;
        this.eventType = "BOOKED"; // sensible default
        this.createdAt = LocalDateTime.now();
    }

    public EmailMessage(String to, String subject, String body, String eventType) {
        this.to = to;
        this.subject = subject;
        this.body = body;
        this.eventType = eventType;
        this.createdAt = LocalDateTime.now();
    }

    public String getTo() {
        return to;
    }

    public void setTo(String to) {
        this.to = to;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}


