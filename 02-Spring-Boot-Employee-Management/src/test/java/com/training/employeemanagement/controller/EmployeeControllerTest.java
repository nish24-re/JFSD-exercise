package com.training.employeemanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.employeemanagement.dto.EmployeeRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private EmployeeRequest sampleRequest(String email, String mobile) {
        EmployeeRequest r = new EmployeeRequest();
        r.setFirstName("Karthik");
        r.setLastName("Subramanian");
        r.setEmail(email);
        r.setMobileNumber(mobile);
        r.setDateOfBirth(LocalDate.of(1997, 8, 20));
        r.setGender("MALE");
        r.setDepartment("IT");
        r.setDesignation("Backend Developer");
        r.setSalary(55000.0);
        r.setJoiningDate(LocalDate.now());
        r.setEmploymentType("FULL_TIME");
        r.setExperience(2);
        r.setSkills(List.of("Java", "Spring Boot", "MongoDB"));
        r.setPinCode("600001");
        r.setAddress("45 Mount Road, Anna Salai, Chennai");
        return r;
    }

    @Test
    void crudAndFilterEndpoints_returnExpectedResponses() throws Exception {
        EmployeeRequest createReq = sampleRequest("karthik@example.com", "9876543210");

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.employeeId").value(1))
                .andExpect(jsonPath("$.data.department").value("IT"));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].email").value("karthik@example.com"));

        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Karthik"));

        EmployeeRequest updateReq = sampleRequest("karthik@example.com", "9876543210");
        updateReq.setDesignation("Senior Backend Developer");
        mockMvc.perform(put("/api/employees/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.designation").value("Senior Backend Developer"));

        mockMvc.perform(get("/api/employees/department/IT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(get("/api/employees/type/FULL_TIME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        mockMvc.perform(delete("/api/employees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Employee deleted successfully"));

        mockMvc.perform(get("/api/employees/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void create_returns400OnValidationAnd409OnDuplicate() throws Exception {
        EmployeeRequest invalid = new EmployeeRequest();
        invalid.setFirstName("A");
        invalid.setEmail("bad");
        invalid.setMobileNumber("123");
        invalid.setSalary(500.0);
        invalid.setPinCode("12");
        invalid.setAddress("short");
        invalid.setSkills(List.of());

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors.firstName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists());

        EmployeeRequest valid = sampleRequest("dup@example.com", "9123456789");
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void create_returns400OnInvalidBusinessRule() throws Exception {
        EmployeeRequest badDept = sampleRequest("hr@example.com", "9988776655");
        badDept.setDepartment("INVALID_DEPT");

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badDept)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid request"));
    }
}
