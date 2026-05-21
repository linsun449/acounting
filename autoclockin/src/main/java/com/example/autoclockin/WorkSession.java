package com.example.autoclockin;

public class WorkSession {

    public long id;
    public long startTime;
    public Long endTime;
    public boolean isOngoing;
    public boolean checked = false;

    public WorkSession(long startTime, long endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.isOngoing = false;
    }

    public WorkSession(long id, long startTime, Long endTime, boolean onGoing) {
        this.id = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.isOngoing = onGoing;

    }

    public WorkSession(long startTime) {
        this.startTime = startTime;
        this.endTime = null;
        this.isOngoing = true;
    }
}
