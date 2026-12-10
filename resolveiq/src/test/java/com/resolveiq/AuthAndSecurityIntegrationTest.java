package com.resolveiq;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.User;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.repository.*;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private TicketRepository ticketRepository;
    @Autowired private TicketAssignmentRepository assignmentRepository;
    @Autowired private TicketCommentRepository commentRepository;
    @Autowired private TicketHistoryRepository historyRepository;
    @Autowired private AiAnalysisRepository aiAnalysisRepository;
    @Autowired private TeamMembershipRepository membershipRepository;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private ChatModel chatModel;
    @MockitoBean private EmbeddingModel embeddingModel;

    private User employeeA;
    private User employeeB;
    private User engineer;
    private User admin;
    private Ticket employeeATicket;

    @BeforeEach
    void setUp() {
        aiAnalysisRepository.deleteAll();
        commentRepository.deleteAll();
        historyRepository.deleteAll();
        assignmentRepository.deleteAll();
        ticketRepository.deleteAll();
        membershipRepository.deleteAll();
        teamRepository.deleteAll();
        userRepository.deleteAll();

        employeeA = createUser("Alice Employee", "alice@resolveiq.test", "Password123!", "EMPLOYEE", true);
        employeeB = createUser("Bob Employee", "bob@resolveiq.test", "Password123!", "EMPLOYEE", true);
        engineer = createUser("Eve Engineer", "eve@resolveiq.test", "Password123!", "SUPPORT_ENGINEER", true);
        admin = createUser("Adam Admin", "admin@resolveiq.test", "Password123!", "ADMIN", true);

        Ticket t = new Ticket();
        t.setTitle("Private Laptop Issue");
        t.setDescription("My corporate laptop battery drains rapidly.");
        t.setPriority(TicketPriority.MEDIUM);
        t.setCreatedBy(employeeA);
        employeeATicket = ticketRepository.save(t);
    }

    private User createUser(String name, String email, String rawPassword, String role, boolean active) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setActive(active);
        return userRepository.save(u);
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void publicRegistrationAlwaysCreatesEmployeeAndRejectsDuplicates() throws Exception {
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "New Hire",
                                  "email": "newhire@resolveiq.test",
                                  "password": "Password123!",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("EMPLOYEE"))
                .andExpect(jsonPath("$.active").value(true));

        // Duplicate email returns 409 Conflict
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Duplicate",
                                  "email": "newhire@resolveiq.test",
                                  "password": "Password123!"
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void unauthenticatedRequestsReturn401Json() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesJwtTokenImmediately() throws Exception {
        String token = loginAndGetToken(employeeA.getEmail(), "Password123!");

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(employeeA.getEmail()));

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deactivatedUserCannotLogin() throws Exception {
        createUser("Inactive User", "inactive@resolveiq.test", "Password123!", "EMPLOYEE", false);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "inactive@resolveiq.test",
                                "password", "Password123!"
                        ))))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotAccessAdminOrEngineerEndpointsOrOtherEmployeeTickets() throws Exception {
        String empBToken = loginAndGetToken(employeeB.getEmail(), "Password123!");

        // Cannot view employee A's ticket, comments, history, or AI analysis
        mockMvc.perform(get("/api/tickets/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/ticket-comments/ticket/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/ticket-comments")
                        .header("Authorization", "Bearer " + empBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ticketId", employeeATicket.getId(),
                                "userId", employeeA.getId(),
                                "comment", "Trying to spoof comment"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/ticket-history/ticket/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        // Cannot access Admin or Support Engineer endpoints
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + empBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Rogue Team"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/knowledge")
                        .header("Authorization", "Bearer " + empBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Rogue KB",
                                "content", "Should fail"
                        ))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dashboard/engineer")
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/assignments/smart-recommendations/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + empBToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void supportEngineerCannotViewUnassignedTicketsOrAdminEndpoints() throws Exception {
        String engToken = loginAndGetToken(engineer.getEmail(), "Password123!");

        mockMvc.perform(get("/api/tickets/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/tickets/" + employeeATicket.getId())
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/settings")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isForbidden());

        // Admin can access admin dashboard and settings
        String adminToken = loginAndGetToken(admin.getEmail(), "Password123!");
        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }
}
