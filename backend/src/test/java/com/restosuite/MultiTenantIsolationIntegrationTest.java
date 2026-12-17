package com.restosuite;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.restosuite.identidadusuarios.domain.port.out.EmailSenderPort;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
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

    @MockitoBean
    private EmailSenderPort emailSenderPort;

    private final Map<String, String> capturedOtpByEmail = new ConcurrentHashMap<>();

    @BeforeEach
    void captureSentOtps() {
        capturedOtpByEmail.clear();
        doAnswer(invocation -> {
            String email = invocation.getArgument(0);
            String code = invocation.getArgument(3);
            capturedOtpByEmail.put(email.toLowerCase(), code);
            return null;
        }).when(emailSenderPort).sendLoginVerificationCode(
                anyString(), anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void enforcesZeroTenantEmailOtpLoginRbacIsolationSessionRevocationAndRls() throws Exception {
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
                .andExpect(jsonPath("$.errors.privacyConsentAccepted").exists());

        // 2. Register Tenant 1 & Tenant 2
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

        // 3. Login with ONLY email + password (auto-routed via master.auth_directory) + Email OTP
        String gerenteToken = loginWithEmailOtp(
                "duena@elpuerto.pe", "PuertoStrongPassword#2026",
                null, null, 900L, "GERENTE", "/r/cevicheria-el-puerto/gerencia");

        // 4. Verify base roles seeded in Tenant 1 schema (GERENTE, ADMINISTRADOR, CAJERO, MOZO)
        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + gerenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        // 5. GERENTE creates a scalable custom role COCINA for Tenant 1 only
        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + gerenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "COCINA",
                                  "displayName": "Jefe de Cocina",
                                  "description": "Comandas KDS e insumos",
                                  "administrative": false,
                                  "permissions": ["TENANT_READ", "ORDERS_TAKE", "INVENTORY_MANAGE"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COCINA"));

        // 6. Cross-tenant header mismatch with Tenant 1 JWT is rejected (403)
        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + gerenteToken)
                        .header("X-Tenant-Slug", "polleria-don-pepe"))
                .andExpect(status().isForbidden());

        // 7. GERENTE creates ADMINISTRADOR, MOZO, and CAJERO (without bound device initially)
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + gerenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Ana Administradora",
                                  "email": "admin@elpuerto.pe",
                                  "password": "AdminStrongPassword#2026",
                                  "roleCode": "ADMINISTRADOR",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleCode").value("ADMINISTRADOR"));

        MvcResult waiterCreated = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + gerenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Carlos Mozo",
                                  "email": "mozo@elpuerto.pe",
                                  "password": "WaiterStrongPassword#2026",
                                  "roleCode": "MOZO",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleCode").value("MOZO"))
                .andReturn();
        String waiterId = objectMapper.readTree(waiterCreated.getResponse().getContentAsString()).get("id").asText();

        MvcResult cashierCreated = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + gerenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Lucía Cajera",
                                  "email": "caja@elpuerto.pe",
                                  "password": "CashierStrongPassword#2026",
                                  "roleCode": "CAJERO",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roleCode").value("CAJERO"))
                .andReturn();
        String cashierId = objectMapper.readTree(cashierCreated.getResponse().getContentAsString()).get("id").asText();

        // 8. Anti-privilege-escalation: ADMINISTRADOR cannot create a GERENTE or manage roles
        String adminToken = loginWithEmailOtp(
                "admin@elpuerto.pe", "AdminStrongPassword#2026",
                "WEB_ADMIN", null, 900L, "ADMINISTRADOR", "/r/cevicheria-el-puerto/admin");

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Fake Gerente",
                                  "email": "fake@elpuerto.pe",
                                  "password": "FakeStrongPassword#2026",
                                  "roleCode": "GERENTE",
                                  "privacyConsentAccepted": true
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/roles")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SUPER_ADMIN",
                                  "displayName": "Escalado",
                                  "administrative": true,
                                  "permissions": ["ROLES_MANAGE"]
                                }
                                """))
                .andExpect(status().isForbidden());

        // 9. RBAC least privilege + real-time session revocation for MOZO
        String waiterToken = loginWithEmailOtp(
                "mozo@elpuerto.pe", "WaiterStrongPassword#2026",
                "MOBILE_WAITER", null, 3600L, "MOZO", "/r/cevicheria-el-puerto/salon");

        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + waiterToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + waiterToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/users/{userId}/revoke-sessions", waiterId)
                        .header("Authorization", "Bearer " + gerenteToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + waiterToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("session-revoked"));

        String freshWaiterToken = loginWithEmailOtp(
                "mozo@elpuerto.pe", "WaiterStrongPassword#2026",
                "MOBILE_WAITER", null, 3600L, "MOZO", "/r/cevicheria-el-puerto/salon");

        mockMvc.perform(patch("/api/v1/users/{userId}/status", waiterId)
                        .header("Authorization", "Bearer " + gerenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "DISABLED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));

        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + freshWaiterToken))
                .andExpect(status().isUnauthorized());

        // 10. Fixed terminal authorization & live device revocation
        mockMvc.perform(post("/api/v1/users/{userId}/devices", cashierId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "deviceType": "FIXED_CASHIER",
                                  "deviceFingerprint": "POS-CAJA-01-FP"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true));

        String cashierToken = loginWithEmailOtp(
                "caja@elpuerto.pe", "CashierStrongPassword#2026",
                "FIXED_CASHIER", "POS-CAJA-01-FP", 43200L, "CAJERO", "/r/cevicheria-el-puerto/caja");

        mockMvc.perform(delete("/api/v1/users/{userId}/devices/{fingerprint}", cashierId, "POS-CAJA-01-FP")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/tenants/current")
                        .header("Authorization", "Bearer " + cashierToken))
                .andExpect(status().isUnauthorized());

        // 11. Tenant 2 isolation: only 4 base roles and 1 user
        String tenant2Token = loginWithEmailOtp(
                "dueno@donpepe.pe", "PepeStrongPassword#2026",
                null, null, 900L, "GERENTE", "/r/polleria-don-pepe/gerencia");

        mockMvc.perform(get("/api/v1/roles")
                        .header("Authorization", "Bearer " + tenant2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));

        mockMvc.perform(get("/api/v1/users")
                        .header("Authorization", "Bearer " + tenant2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("dueno@donpepe.pe"));

        // 12. Ley 29733 export + audit logs
        mockMvc.perform(get("/api/v1/users/me/privacy-export")
                        .header("Authorization", "Bearer " + gerenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value("duena@elpuerto.pe"))
                .andExpect(jsonPath("$.privacyPolicyVersion").value("2026.1-pe"));

        mockMvc.perform(get("/api/v1/audit-logs")
                        .header("Authorization", "Bearer " + gerenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").exists());

        // 13. PostgreSQL RLS & audit log immutability proof
        verifyDatabaseRlsAndAuditImmutability();
    }

    private String loginWithEmailOtp(
            String email,
            String password,
            String deviceTypeHeader,
            String fingerprintHeader,
            long expectedTtl,
            String expectedRole,
            String expectedLandingPath) throws Exception {
        MockHttpServletRequestBuilder loginReq = post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "email": "%s",
                          "password": "%s"
                        }
                        """.formatted(email, password));
        if (deviceTypeHeader != null) {
            loginReq.header("X-Device-Type", deviceTypeHeader);
        }
        if (fingerprintHeader != null) {
            loginReq.header("X-Device-Fingerprint", fingerprintHeader);
        }

        MvcResult challengeRes = mockMvc.perform(loginReq)
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Rate-Limit-Remaining"))
                .andExpect(jsonPath("$.verificationRequired").value(true))
                .andExpect(jsonPath("$.challengeId").exists())
                .andExpect(jsonPath("$.accessToken").doesNotExist())
                .andReturn();

        String challengeId = objectMapper.readTree(challengeRes.getResponse().getContentAsString())
                .get("challengeId").asText();
        String otpCode = capturedOtpByEmail.get(email.toLowerCase());
        assertThat(otpCode).matches("^\\d{6}$");

        MvcResult verifyRes = mockMvc.perform(post("/api/v1/auth/verify-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "challengeId": "%s",
                                  "code": "%s"
                                }
                                """.formatted(challengeId, otpCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInSeconds").value(expectedTtl))
                .andExpect(jsonPath("$.roleCode").value(expectedRole))
                .andExpect(jsonPath("$.landingPath").value(expectedLandingPath))
                .andReturn();

        JsonNode json = objectMapper.readTree(verifyRes.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private void verifyDatabaseRlsAndAuditImmutability() throws SQLException {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), "restosuite_app", "restosuite_test_password")) {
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
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT count(*) FROM tenant_cevicheria_el_puerto.roles")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isZero();
            }

            try (PreparedStatement setTenant = conn.prepareStatement(
                    "SELECT set_config('app.current_tenant', ?, false)")) {
                setTenant.setString(1, "tenant_cevicheria_el_puerto");
                setTenant.execute();
            }
            try (Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery("SELECT count(*) FROM tenant_cevicheria_el_puerto.users")) {
                assertThat(rs.next()).isTrue();
                assertThat(rs.getInt(1)).isEqualTo(4);
            }

            try (Statement stmt = conn.createStatement()) {
                assertThatThrownBy(() -> stmt.executeUpdate(
                        "UPDATE tenant_cevicheria_el_puerto.audit_logs SET action = 'TAMPERED'"))
                        .isInstanceOf(SQLException.class)
                        .hasMessageContaining("immutable");
            }
        }
    }
}
