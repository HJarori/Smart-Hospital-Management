package com.hospital;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HospitalManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void testFullAppointmentAndEmergencyQueueFlow() throws Exception {
        // 1. Register two patients
        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"age\":28,\"gender\":\"Female\",\"phone\":\"9876543210\",\"email\":\"alice@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(post("/api/patients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"age\":45,\"gender\":\"Male\",\"phone\":\"9876543211\",\"email\":\"bob@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2));

        // 2. Register a doctor with specializationName
        mockMvc.perform(post("/api/doctors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dr. Sharma\",\"email\":\"sharma@hospital.com\",\"phone\":\"9988776655\",\"specializationName\":\"Cardiology\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.specializationName").value("Cardiology"))
                .andExpect(jsonPath("$.available").value(true));

        // 3. Get available doctors
        mockMvc.perform(get("/api/doctors?available=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dr. Sharma"));

        // 4. Book normal appointment (token 1)
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":1,\"doctorId\":1,\"appointmentDate\":\"2026-12-20\",\"appointmentTime\":\"10:00:00\",\"emergency\":false,\"symptoms\":\"Checkup\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value(1))
                .andExpect(jsonPath("$.status").value("WAITING"));

        // 5. Prevent duplicate appointment slot
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":2,\"doctorId\":1,\"appointmentDate\":\"2026-12-20\",\"appointmentTime\":\"10:00:00\",\"emergency\":false}"))
                .andExpect(status().isBadRequest());

        // 6. Book emergency appointment at another slot (token 2, emergency=true)
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":2,\"doctorId\":1,\"appointmentDate\":\"2026-12-20\",\"appointmentTime\":\"10:30:00\",\"emergency\":true,\"symptoms\":\"Chest pain\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value(2))
                .andExpect(jsonPath("$.emergency").value(true));

        // 7. Priority queue puts emergency patient (Bob) first!
        mockMvc.perform(get("/api/appointments/queue"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientName").value("Bob"))
                .andExpect(jsonPath("$[0].emergency").value(true))
                .andExpect(jsonPath("$[1].patientName").value("Alice"));

        // 8. Get appointment by id
        mockMvc.perform(get("/api/appointments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientName").value("Alice"));

        // 9. Update appointment status
        mockMvc.perform(put("/api/appointments/2/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}
