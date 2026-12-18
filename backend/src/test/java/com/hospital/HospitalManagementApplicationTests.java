package com.hospital;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.repository.AdminRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class HospitalManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminRepository adminRepository;

    @Test
    void testRoleBasedHospitalManagementFlow() throws Exception {
        // 0. Only one default Admin account exists
        assertEquals(1, adminRepository.count());

        // Admin wrong password fails
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"identifier\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        // 1. Admin logs in with default credentials
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"identifier\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        String adminToken = extractToken(adminLoginRes);

        // 2. Patient self-registration rejects non-10-digit phone numbers
        mockMvc.perform(post("/api/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"InvalidPhone\",\"age\":28,\"gender\":\"Female\",\"phone\":\"98765432101\",\"email\":\"invalid@example.com\",\"password\":\"alice123\"}"))
                .andExpect(status().isBadRequest());

        // Patient self-registers and gets token
        MvcResult patientRegRes = mockMvc.perform(post("/api/auth/register/patient")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"age\":28,\"gender\":\"Female\",\"phone\":\"9876543210\",\"email\":\"alice@example.com\",\"password\":\"alice123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andReturn();
        String aliceToken = extractToken(patientRegRes);
        long aliceId = extractUserId(patientRegRes);

        // Patient login works
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"PATIENT\",\"identifier\":\"alice@example.com\",\"password\":\"alice123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"));

        // Patient cannot register a doctor or view all patients or view queue
        mockMvc.perform(post("/api/doctors")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dr. Fake\",\"email\":\"fake@hospital.com\",\"phone\":\"9988776655\",\"specializationName\":\"Cardiology\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/patients")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/appointments/queue")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isForbidden());

        // 3. Admin registers a second patient (Bob)
        MvcResult bobRes = mockMvc.perform(post("/api/patients")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bob\",\"age\":45,\"gender\":\"Male\",\"phone\":\"9876543211\",\"email\":\"bob@example.com\",\"password\":\"bob123\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long bobId = objectMapper.readTree(bobRes.getResponse().getContentAsString()).get("id").asLong();

        // 4. Admin registers a doctor with password and time slots
        MvcResult docRes = mockMvc.perform(post("/api/doctors")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Dr. Sharma\",\"email\":\"sharma@hospital.com\",\"phone\":\"9988776655\",\"specializationName\":\"Cardiology\",\"password\":\"doc123\",\"availableSlots\":[\"09:00\",\"10:00\",\"11:00\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.specializationName").value("Cardiology"))
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.availableSlots[0]").value("09:00"))
                .andReturn();
        long doctorId = objectMapper.readTree(docRes.getResponse().getContentAsString()).get("id").asLong();

        // 5. Doctor logs in, updates slots & availability
        MvcResult docLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DOCTOR\",\"identifier\":\"sharma@hospital.com\",\"password\":\"doc123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DOCTOR"))
                .andReturn();
        String doctorToken = extractToken(docLoginRes);

        mockMvc.perform(put("/api/doctors/" + doctorId + "/slots")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"availableSlots\":[\"10:00\",\"10:30\",\"11:00\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableSlots[1]").value("10:30"));

        mockMvc.perform(put("/api/doctors/" + doctorId + "/availability?available=false")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(put("/api/doctors/" + doctorId + "/availability?available=true")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        // 6. Patient views available doctors & time slots
        String tomorrow = LocalDate.now().plusDays(1).toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        mockMvc.perform(get("/api/doctors")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Dr. Sharma"));

        mockMvc.perform(get("/api/doctors/" + doctorId + "/slots?date=" + tomorrow)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].time").value("10:00"))
                .andExpect(jsonPath("$[0].booked").value(false));

        // 7. Patient CANNOT book appointment previous from today's date
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":" + doctorId + ",\"appointmentDate\":\"" + yesterday + "\",\"appointmentTime\":\"10:00:00\",\"emergency\":false,\"symptoms\":\"Checkup\"}"))
                .andExpect(status().isBadRequest());

        // Patient CANNOT book outside doctor's time slots
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":" + doctorId + ",\"appointmentDate\":\"" + tomorrow + "\",\"appointmentTime\":\"08:00:00\",\"emergency\":false,\"symptoms\":\"Checkup\"}"))
                .andExpect(status().isBadRequest());

        // 8. Patient books normal appointment for tomorrow (token 1)
        MvcResult appt1Res = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"doctorId\":" + doctorId + ",\"appointmentDate\":\"" + tomorrow + "\",\"appointmentTime\":\"10:00:00\",\"emergency\":false,\"symptoms\":\"Checkup\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value(1))
                .andExpect(jsonPath("$.patientId").value(aliceId))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andReturn();
        long appt1Id = objectMapper.readTree(appt1Res.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate slot rejected
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + bobId + ",\"doctorId\":" + doctorId + ",\"appointmentDate\":\"" + tomorrow + "\",\"appointmentTime\":\"10:00:00\",\"emergency\":false}"))
                .andExpect(status().isBadRequest());

        // 9. Admin books emergency appointment for Bob (token 2)
        MvcResult appt2Res = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"patientId\":" + bobId + ",\"doctorId\":" + doctorId + ",\"appointmentDate\":\"" + tomorrow + "\",\"appointmentTime\":\"10:30:00\",\"emergency\":true,\"symptoms\":\"Chest pain\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tokenNumber").value(2))
                .andExpect(jsonPath("$.emergency").value(true))
                .andReturn();
        long appt2Id = objectMapper.readTree(appt2Res.getResponse().getContentAsString()).get("id").asLong();

        // 10. Patient sees only own appointments; Doctor sees his appointments; Admin sees priority queue
        mockMvc.perform(get("/api/appointments/my")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].patientName").value("Alice"));

        mockMvc.perform(get("/api/appointments/my")
                        .header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].patientName").value("Bob"));

        mockMvc.perform(get("/api/appointments/queue")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].patientName").value("Bob"))
                .andExpect(jsonPath("$[0].emergency").value(true))
                .andExpect(jsonPath("$[1].patientName").value("Alice"));

        // 11. Doctor and Patient CANNOT mark appointments completed or not
        mockMvc.perform(put("/api/appointments/" + appt2Id + "/completion")
                        .header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/appointments/" + appt1Id + "/status")
                        .header("Authorization", "Bearer " + aliceToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}"))
                .andExpect(status().isForbidden());

        // 12. Admin marks appointment completed and not completed, and sees all patients/doctors/appointments
        mockMvc.perform(put("/api/appointments/" + appt2Id + "/completion")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(put("/api/appointments/" + appt2Id + "/completion")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"completed\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"));

        mockMvc.perform(get("/api/patients")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/appointments")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    private String extractToken(MvcResult res) throws Exception {
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private long extractUserId(MvcResult res) throws Exception {
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("userId").asLong();
    }
}
