package com.hospital.dto;

import jakarta.validation.constraints.NotNull;

public class AppointmentCompletionDto {

    @NotNull(message = "Completed flag is required")
    private Boolean completed;

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }
}
