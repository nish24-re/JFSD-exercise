package com.training.employeemanagement.service;

import com.training.employeemanagement.common.exception.DuplicateEmployeeException;
import com.training.employeemanagement.common.exception.ResourceNotFoundException;
import com.training.employeemanagement.dto.EmployeeRequest;
import com.training.employeemanagement.dto.EmployeeResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeServiceTest {

    private EmployeeService service;

    @BeforeEach
    void setUp() {
        service = new EmployeeService();
    }

    private EmployeeRequest validRequest(String email, String mobile) {
        EmployeeRequest r = new EmployeeRequest();
        r.setFirstName("  Priya ");
        r.setLastName(" Nair ");
        r.setEmail("  " + email + " ");
        r.setMobileNumber(mobile);
        r.setDateOfBirth(LocalDate.of(1998, 5, 14));
        r.setGender("female");
        r.setDepartment("it");
        r.setDesignation(" Software Engineer ");
        r.setSalary(65000.0);
        r.setJoiningDate(LocalDate.now());
        r.setEmploymentType("full_time");
        r.setExperience(3);
        r.setSkills(List.of("Java", "Spring Boot"));
        r.setPinCode("600119");
        r.setAddress("  12 OMR Road, Sholinganallur, Chennai ");
        return r;
    }

    @Test
    void createEmployee_normalizesFieldsAndAssignsSequentialId() {
        EmployeeResponse created = service.createEmployee(validRequest("PRIYA.NAIR@Example.COM", "9876543210"));

        assertEquals(1, created.employeeId());
        assertEquals("Priya", created.firstName());
        assertEquals("priya.nair@example.com", created.email());
        assertEquals("FEMALE", created.gender());
        assertEquals("IT", created.department());
        assertEquals("FULL_TIME", created.employmentType());
    }

    @Test
    void createEmployee_rejectsUnder18Age() {
        EmployeeRequest underage = validRequest("young@example.com", "9876543211");
        underage.setDateOfBirth(LocalDate.now().minusYears(17));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.createEmployee(underage));
        assertEquals("Employee must be at least 18 years old", ex.getMessage());
    }

    @Test
    void createEmployee_rejectsInvalidDepartmentGenderOrType() {
        EmployeeRequest badDept = validRequest("a@example.com", "9876543211");
        badDept.setDepartment("LOGISTICS");
        assertThrows(IllegalArgumentException.class, () -> service.createEmployee(badDept));

        EmployeeRequest badGender = validRequest("b@example.com", "9876543212");
        badGender.setGender("UNKNOWN");
        assertThrows(IllegalArgumentException.class, () -> service.createEmployee(badGender));

        EmployeeRequest badType = validRequest("c@example.com", "9876543213");
        badType.setEmploymentType("INTERN");
        assertThrows(IllegalArgumentException.class, () -> service.createEmployee(badType));
    }

    @Test
    void createEmployee_rejectsDuplicateEmailOrMobile() {
        service.createEmployee(validRequest("dup@example.com", "9876543210"));

        EmployeeRequest dupEmail = validRequest("DUP@example.com", "9999999999");
        assertThrows(DuplicateEmployeeException.class, () -> service.createEmployee(dupEmail));

        EmployeeRequest dupMobile = validRequest("other@example.com", "9876543210");
        assertThrows(DuplicateEmployeeException.class, () -> service.createEmployee(dupMobile));
    }

    @Test
    void updateAndFilterAndDelete_workEndToEnd() {
        EmployeeResponse first = service.createEmployee(validRequest("one@example.com", "9000000001"));
        EmployeeRequest secondReq = validRequest("two@example.com", "9000000002");
        secondReq.setDepartment("HR");
        secondReq.setEmploymentType("CONTRACT");
        service.createEmployee(secondReq);

        EmployeeRequest updateReq = validRequest("one@example.com", "9000000001");
        updateReq.setSalary(80000.0);
        EmployeeResponse updated = service.updateEmployee(first.employeeId(), updateReq);
        assertEquals(80000.0, updated.salary());

        assertEquals(1, service.getByDepartment("it").size());
        assertEquals(1, service.getByType("contract").size());

        service.deleteEmployee(first.employeeId());
        assertEquals(1, service.getAllEmployees().size());
        assertThrows(ResourceNotFoundException.class, () -> service.getEmployeeById(first.employeeId()));
    }
}
