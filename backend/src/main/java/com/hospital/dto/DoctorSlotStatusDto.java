package com.hospital.dto;

public class DoctorSlotStatusDto {

    private String time;
    private boolean booked;

    public DoctorSlotStatusDto() {
    }

    public DoctorSlotStatusDto(String time, boolean booked) {
        this.time = time;
        this.booked = booked;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public boolean isBooked() {
        return booked;
    }

    public void setBooked(boolean booked) {
        this.booked = booked;
    }
}
