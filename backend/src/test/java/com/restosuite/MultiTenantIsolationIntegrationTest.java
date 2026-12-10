package com.restosuite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MultiTenantIsolationIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("restosuite")
            .withUsername("postgres")
            .withPassword("postgres_test")
            .withInitScript("postgres/test-init.sql");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "restosuite_app");
        registry.add("spring.datasource.password", () -> "restosuite_test_password");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void enforcesSchemaIsolationRlsRbacDeviceBindingAndImmutableAuditAcrossTwoTenants() throws Exception {
        // 1. Ley 29733 consent is mandatory on registration
        mockMvc.perform(post("/api/v1/tenants/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slug": "sin-consentimiento",
                                  "businessName": "Sin Consentimiento S.A.C.",
                                  "ruc": "20131312955",
                                  "ownerFullName": "Test Owner",
                                  "ownerEmail": "owner@noconsent.pe",
                                  "ownerPassword": "SuperSecurePassword123!",
                                  "privacyConsentAccepted": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("privacy-consent-required"));

        // 2. Register Tenant 1
        mockMvc.perform(post("/api/v1/tenants/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slug": "cevicheria-el-puerto",
                                  "businessName": "Cevichería El Puerto S.A.C.",
                                  "ruc": "20601234565",
                                  "ownerFullName": "María Elena Quispe",
                                  "ownerEmail": "duena@elpuerto.pe",
                                  "ownerPassword": "PuertoStrongPassword#2026",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("cevicheria-el-puerto"))
                .andExpect(jsonPath("$.schemaName").value("tenant_cevicheria_el_puerto"));

        // 3. Register Tenant 2
        mockMvc.perform(post("/api/v1/tenants/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "slug": "polleria-don-pepe",
                                  "businessName": "Pollería Don Pepe E.I.R.L.",
                                  "ruc": "20609876540",
                                  "ownerFullName": "Pepe Huamán",
                                  "ownerEmail": "dueno@donpepe.pe",
                                  "ownerPassword": "PepeStrongPassword#2026",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("polleria-don-pepe"))
                .andExpect(jsonPath("$.schemaName").value("tenant_polleria_don_pepe"));

        // 4. Login as Tenant 1 OWNER (short admin TTL + rate limit header)
        String tenant1OwnerToken = loginAndGetToken(
                "cevicheria-el-puerto", "duena@elpuerto.pe", "PuertoStrongPassword#2026",
                "WEB_ADMIN", null, 900L);

        // 5. Verify current tenant and profile
        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + tenant1OwnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("cevicheria-el-puerto"))
                .andExpect(jsonPath("$.schemaName").value("tenant_cevicheria_el_puerto"));

        // 6. Cross-tenant header/subdomain mismatch with Tenant 1 JWT is rejected (403)
        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + tenant1OwnerToken)
                        .header("X-Tenant-Slug", "polleria-don-pepe"))
                .andExpect(status().isForbidden());

        // 7. Tenant 1 OWNER creates a WAITER and a device-bound CASHIER
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + tenant1OwnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Carlos Mesero",
                                  "email": "mesero@elpuerto.pe",
                                  "password": "WaiterStrongPassword#2026",
                                  "role": "WAITER",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("WAITER"));

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + tenant1OwnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Lucía Caja",
                                  "email": "caja@elpuerto.pe",
                                  "password": "CashierStrongPassword#2026",
                                  "role": "CASHIER",
                                  "boundDeviceFingerprint": "POS-CAJA-01-FP",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CASHIER"));

        // 8. RBAC least privilege: WAITER cannot list users or view audit logs
        String waiterToken = loginAndGetToken(
                "cevicheria-el-puerto", "mesero@elpuerto.pe", "WaiterStrongPassword#2026",
                "MOBILE_WAITER", null, 3600L);

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + waiterToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + waiterToken))
                .andExpect(status().isForbidden());

        // 9. Fixed terminal device fingerprint binding check
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Tenant-Slug", "cevicheria-el-puerto")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "caja@elpuerto.pe",
                                  "password": "CashierStrongPassword#2026",
                                  "deviceType": "FIXED_CASHIER",
                                  "deviceFingerprint": "ROGUE-TERMINAL-99"
                                }
                                """))
                .andExpect(status().isForbidden());

        loginAndGetToken("cevicheria-el-puerto", "caja@elpuerto.pe", "CashierStrongPassword#2026",
                "FIXED_CASHIER", "POS-CAJA-01-FP", 43200L);

        // 10. Tenant 2 OWNER sees ONLY Tenant 2's single user (strict isolation)
        String tenant2OwnerToken = loginAndGetToken(
                "polleria-don-pepe", "dueno@donpepe.pe", "PepeStrongPassword#2026",
                "WEB_ADMIN", null, 900L);

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + tenant2OwnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("dueno@donpepe.pe"));

        // 11. Ley 29733 personal data export + audit log inspection
        mockMvc.perform(get("/api/v1/users/me/privacy-export")
                        .header("Authorization", "Bearer " + tenant1OwnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("duena@elpuerto.pe"))
                .andExpect(jsonPath("$.privacyPolicyVersion").value("2026.1-pe"));

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + tenant1OwnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").exists());

        // 12. Database defense-in-depth proof: RLS & immutable audit trigger enforced on restosuite_app
        verifyDatabaseRlsAndAuditImmutability();
    }

    private String loginAndGetToken(
            String slug,
            String email,
            String password,
            String deviceType,
            String fingerprint,
            long expectedTtl) throws Exception {
        String body = fingerprint == null
                ? """
                  {
                    "email": "%s",
                    "password": "%s",
                    "deviceType": "%s"
                  }
                  """.formatted(email, password, deviceType)
                : """
                  {
                    "email": "%s",
                    "password": "%s",
                    "deviceType": "%s",
                    "deviceFingerprint": "%s"
                  }
                  """.formatted(email, password, deviceType, fingerprint);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Tenant-Slug", slug)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Rate-Limit-Remaining"))
                .andExpect(jsonPath("$.expiresInSeconds").value(expectedTtl))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private void verifyDatabaseRlsAndAuditImmutability() throws SQLException {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), "restosuite_app", "restosuite_test_password")) {
            // Wrong app.current_tenant -> RLS hides all rows even if schema is explicitly qualified
            try (PreparedStatement setTenant = conn.prepareStatement(
                    "SELECT set_config('app.current_tenant', ?, false)")) {
                setTenant.setString(1, "tenant_polleria_don_pepe");
                setTenant.execute();
            }
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT count(*) FROM tenant_cevicheria_el_puerto.users")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isZero();
            }

            // Matching app.current_tenant -> RLS reveals the 3 users of tenant 1
            try (PreparedStatement setTenant = conn.prepareStatement(
                    "SELECT set_config('app.current_tenant', ?, false)")) {
                setTenant.setString(1, "tenant_cevicheria_el_puerto");
                setTenant.execute();
            }
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT count(*) FROM tenant_cevicheria_el_puerto.users")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(3);
            }

            // Audit log immutability trigger blocks UPDATE
            try (Statement stmt = conn.createStatement()) {
                assertThatThrownBy(() -> stmt.executeUpdate(
                        "UPDATE tenant_cevicheria_el_puerto.audit_logs SET action = 'TAMPERED'"))
                        .isInstanceOf(SQLException.class)
                        .hasMessageContaining("immutable");
            }
        }
    }
}
