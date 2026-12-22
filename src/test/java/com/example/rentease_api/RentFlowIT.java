package com.example.rentease_api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class RentFlowIT {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    MockMvc mockMvc;

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.accessToken");
    }

    private void registerOwner(String name, String email, String password) throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"phone\":\"9876543210\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void fullFlow_registerLoginCreateBuildingRoomTenantRentAndMarkPaid() throws Exception {
        registerOwner("Amit Verma", "amit1@example.com", "Password123");
        String ownerToken = login("amit1@example.com", "Password123");

        String buildingBody = mockMvc.perform(post("/api/v1/buildings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Green View\",\"location\":\"Bengaluru\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number buildingId = JsonPath.read(buildingBody, "$.id");

        String roomBody = mockMvc.perform(post("/api/v1/buildings/" + buildingId + "/rooms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"101\",\"roomType\":\"2_BHK\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number roomId = JsonPath.read(roomBody, "$.id");

        String tenantBody = mockMvc.perform(post("/api/v1/tenants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Rahul","email":"rahul1@example.com","password":"Password123",
                                 "tenantType":"FAMILY","roomId":%s,"peopleCount":2,
                                 "monthlyRent":15000,"depositAmount":30000,"moveInDate":"2026-12-01"}
                                   """.formatted(roomId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number tenantId = JsonPath.read(tenantBody, "$.id");

        String paymentBody = mockMvc.perform(post("/api/v1/tenants/" + tenantId + "/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentType\":\"MONTHLY_RENT\",\"amount\":15000,\"billingMonth\":\"2026-12\",\"dueDate\":\"2026-12-10\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number paymentId = JsonPath.read(paymentBody, "$.id");

        mockMvc.perform(put("/api/v1/payments/" + paymentId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAID\",\"paymentDate\":\"2026-12-08\",\"referenceNumber\":\"UPI-1001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void requestWithoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/buildings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPassword_returns401() throws Exception {
        registerOwner("Amit Two", "amit2@example.com", "Password123");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"amit2@example.com\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void managerReadsUnassignedBuilding_returns403() throws Exception {
        registerOwner("Owner Three", "owner3@example.com", "Password123");
        String ownerToken = login("owner3@example.com", "Password123");

        String buildingBody = mockMvc.perform(post("/api/v1/buildings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Unassigned Bldg\",\"location\":\"Pune\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number buildingId = JsonPath.read(buildingBody, "$.id");

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Manager Three\",\"email\":\"mgr3@example.com\",\"phone\":\"9876543211\",\"password\":\"Password123\"}"))
                .andExpect(status().isCreated());
        String mgrToken = login("mgr3@example.com", "Password123");

        mockMvc.perform(get("/api/v1/buildings/" + buildingId)
                        .header("Authorization", "Bearer " + mgrToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void tenantReadsAnotherTenantsRecord_andCallsOwnerEndpoint_returns403() throws Exception {
        registerOwner("Owner Four", "owner4@example.com", "Password123");
        String ownerToken = login("owner4@example.com", "Password123");

        String bBody = mockMvc.perform(post("/api/v1/buildings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bldg Four\",\"location\":\"Delhi\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number bId = JsonPath.read(bBody, "$.id");

        String r1 = mockMvc.perform(post("/api/v1/buildings/" + bId + "/rooms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"101\",\"roomType\":\"1_BHK\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number r1Id = JsonPath.read(r1, "$.id");

        String r2 = mockMvc.perform(post("/api/v1/buildings/" + bId + "/rooms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"102\",\"roomType\":\"1_BHK\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number r2Id = JsonPath.read(r2, "$.id");

        mockMvc.perform(post("/api/v1/tenants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"T1","email":"t1_4@example.com","password":"Password123",
                                 "tenantType":"BACHELOR","roomId":%s,"peopleCount":1,
                                 "monthlyRent":10000,"depositAmount":20000,"moveInDate":"2026-12-01"}
                                """.formatted(r1Id)))
                .andExpect(status().isCreated());

        String t2Body = mockMvc.perform(post("/api/v1/tenants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"T2","email":"t2_4@example.com","password":"Password123",
                                 "tenantType":"BACHELOR","roomId":%s,"peopleCount":1,
                                 "monthlyRent":10000,"depositAmount":20000,"moveInDate":"2026-12-01"}
                                """.formatted(r2Id)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number t2Id = JsonPath.read(t2Body, "$.id");

        String t1Token = login("t1_4@example.com", "Password123");

        mockMvc.perform(get("/api/v1/tenants/" + t2Id)
                        .header("Authorization", "Bearer " + t1Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/buildings")
                        .header("Authorization", "Bearer " + t1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Hack\",\"location\":\"Nowhere\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateRoom_occupiedRoom_andDuplicateDeposit_return409_andTenantPaysRent() throws Exception {
        registerOwner("Owner Five", "owner5@example.com", "Password123");
        String ownerToken = login("owner5@example.com", "Password123");

        String bBody = mockMvc.perform(post("/api/v1/buildings")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bldg Five\",\"location\":\"Chennai\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number bId = JsonPath.read(bBody, "$.id");

        String rBody = mockMvc.perform(post("/api/v1/buildings/" + bId + "/rooms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"101\",\"roomType\":\"2_BHK\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number rId = JsonPath.read(rBody, "$.id");

        mockMvc.perform(post("/api/v1/buildings/" + bId + "/rooms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomNumber\":\"101\",\"roomType\":\"2_BHK\"}"))
                .andExpect(status().isConflict());

        String tBody = mockMvc.perform(post("/api/v1/tenants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"T5","email":"t5@example.com","password":"Password123",
                                 "tenantType":"FAMILY","roomId":%s,"peopleCount":2,
                                 "monthlyRent":12000,"depositAmount":24000,"moveInDate":"2026-12-01"}
                                """.formatted(rId)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number tId = JsonPath.read(tBody, "$.id");

        mockMvc.perform(post("/api/v1/tenants")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"T5b","email":"t5b@example.com","password":"Password123",
                                 "tenantType":"FAMILY","roomId":%s,"peopleCount":2,
                                 "monthlyRent":12000,"depositAmount":24000,"moveInDate":"2026-12-01"}
                                """.formatted(rId)))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/tenants/" + tId + "/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentType\":\"DEPOSIT\",\"amount\":24000,\"dueDate\":\"2026-12-01\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tenants/" + tId + "/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentType\":\"DEPOSIT\",\"amount\":24000,\"dueDate\":\"2026-12-01\"}"))
                .andExpect(status().isConflict());

        String rentBody = mockMvc.perform(post("/api/v1/tenants/" + tId + "/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentType\":\"MONTHLY_RENT\",\"amount\":12000,\"billingMonth\":\"2026-12\",\"dueDate\":\"2026-12-10\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number rentId = JsonPath.read(rentBody, "$.id");

        String billBody = mockMvc.perform(post("/api/v1/tenants/" + tId + "/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"paymentType\":\"ELECTRICITY_BILL\",\"amount\":500,\"billingMonth\":\"2026-12\",\"dueDate\":\"2026-12-10\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number billId = JsonPath.read(billBody, "$.id");

        String tenantToken = login("t5@example.com", "Password123");

        mockMvc.perform(post("/api/v1/payments/" + rentId + "/pay")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referenceNumber\":\"UPI-555\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        mockMvc.perform(post("/api/v1/payments/" + billId + "/pay")
                        .header("Authorization", "Bearer " + tenantToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"referenceNumber\":\"UPI-556\"}"))
                .andExpect(status().isForbidden());
    }
}
