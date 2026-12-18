package com.hospital.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public class DoctorSlotsUpdateDto {

    @NotEmpty(message = "At least one time slot is required")
    private List<String> availableSlots;

    public List<String> getAvailableSlots() {
        return availableSlots;
    }

    public void setAvailableSlots(List<String> availableSlots) {
        this.availableSlots = availableSlots;
    }
}
