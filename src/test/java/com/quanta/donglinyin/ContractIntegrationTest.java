package com.quanta.donglinyin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contractdb;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ContractIntegrationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;

    @Test
    void equipmentContractAndAuthentication() throws Exception {
        mockMvc.perform(get("/api/equipments"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        String student = login("stu_a", "StuA@12345");
        mockMvc.perform(get("/api/equipments").header("Authorization", bearer(student))
                        .param("size", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.size").value(50))
                .andExpect(jsonPath("$.data.list[0].id").value(1));

        mockMvc.perform(post("/api/equipments").header("Authorization", bearer(student))
                        .header("Idempotency-Key", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "新设备", "model", "TEST-1", "totalQuantity", 1))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminCreatesAndUpdatesEquipmentIdempotently() throws Exception {
        String admin = login("admin", "Admin@12345");
        String key = UUID.randomUUID().toString();
        String body = json(Map.of("name", "测试离心机", "model", "CF-2026", "category", "仪器",
                "totalQuantity", 2, "remark", "C-201"));
        MvcResult first = mockMvc.perform(post("/api/equipments").header("Authorization", bearer(admin))
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.availableQuantity").value(2)).andReturn();
        long id = objectMapper.readTree(first.getResponse().getContentAsString()).at("/data/id").asLong();
        mockMvc.perform(post("/api/equipments").header("Authorization", bearer(admin))
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mockMvc.perform(patch("/api/equipments/{id}", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("status", "MAINTENANCE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("MAINTENANCE"))
                .andExpect(jsonPath("$.data.availableQuantity").value(0));
    }

    @Test
    void completeBorrowLifecycleAndConflictRules() throws Exception {
        String student = login("stu_a", "StuA@12345");
        String other = login("stu_b", "StuB@12345");
        String admin = login("admin", "Admin@12345");
        String start = OffsetDateTime.now(ZoneOffset.UTC).plusHours(2).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String end = OffsetDateTime.now(ZoneOffset.UTC).plusHours(4).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String body = json(Map.of("equipmentId", 1, "quantity", 1, "startTime", start, "endTime", end,
                "purpose", "模拟电路实验"));
        String key = UUID.randomUUID().toString();

        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        MvcResult created = mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.state").value("PENDING")).andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).at("/data/id").asLong();
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("模拟电路实验", "不同请求体")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_CONFLICT"));
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(other))
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INSUFFICIENT_AVAILABILITY"));
        mockMvc.perform(post("/api/borrow-requests/{id}/cancel", id).header("Authorization", bearer(other)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("NOT_OWNER"));
        mockMvc.perform(get("/api/borrow-requests/{id}", id).header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(id));
        mockMvc.perform(post("/api/borrow-requests/{id}/review", id).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("decision", "APPROVED"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.state").value("APPROVED"));
        mockMvc.perform(post("/api/borrow-requests/{id}/pickup", id).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.state").value("BORROWED"));
        mockMvc.perform(post("/api/borrow-requests/{id}/return", id).header("Authorization", bearer(admin)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.state").value("RETURNED"))
                .andExpect(jsonPath("$.data.overdueDays").value(0));
        mockMvc.perform(post("/api/borrow-requests/{id}/return", id).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));
        mockMvc.perform(get("/api/borrow-requests").header("Authorization", bearer(admin)).param("state", "RETURNED"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/borrow-requests/me").header("Authorization", bearer(student)))
                .andExpect(status().isOk());
    }

    @Test
    void cancellationReleasesAvailabilityAndMaintenanceIsRejected() throws Exception {
        String student = login("stu_a", "StuA@12345");
        String other = login("stu_b", "StuB@12345");
        String start = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String end = OffsetDateTime.now(ZoneOffset.UTC).plusDays(1).plusHours(2).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String body = json(Map.of("equipmentId", 2, "quantity", 3, "startTime", start, "endTime", end,
                "purpose", "电子测量实验"));
        MvcResult created = mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        long id = objectMapper.readTree(created.getResponse().getContentAsString()).at("/data/id").asLong();
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(other))
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INSUFFICIENT_AVAILABILITY"));
        mockMvc.perform(post("/api/borrow-requests/{id}/cancel", id).header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.state").value("CANCELLED"));
        mockMvc.perform(post("/api/borrow-requests/{id}/cancel", id).header("Authorization", bearer(student)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATE_TRANSITION"));
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(other))
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        String maintenanceBody = json(Map.of("equipmentId", 3, "startTime", start, "endTime", end, "purpose", "打印实验"));
        mockMvc.perform(post("/api/borrow-requests").header("Authorization", bearer(student))
                        .header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(maintenanceBody))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EQUIPMENT_UNAVAILABLE"));
    }

    private String login(String username, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("username", username, "password", password))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.tokenType").value("Bearer")).andReturn();
        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = response.at("/data/accessToken").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private String json(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }
}
