package com.resolveiq;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.resolveiq.entity.User;
import com.resolveiq.repository.*;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EndToEndWorkflowIntegrationTest {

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
    @Autowired private KnowledgeEmbeddingRepository embeddingRepository;
    @Autowired private KnowledgeDocumentRepository knowledgeRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private ChatModel chatModel;
    @MockitoBean private EmbeddingModel embeddingModel;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        aiAnalysisRepository.deleteAll();
        commentRepository.deleteAll();
        historyRepository.deleteAll();
        assignmentRepository.deleteAll();
        ticketRepository.deleteAll();
        membershipRepository.deleteAll();
        teamRepository.deleteAll();
        embeddingRepository.deleteAll();
        knowledgeRepository.deleteAll();
        userRepository.deleteAll();

        User admin = new User();
        admin.setFullName("System Admin");
        admin.setEmail("sysadmin@resolveiq.test");
        admin.setPassword(passwordEncoder.encode("AdminPass123!"));
        admin.setRole("ADMIN");
        admin.setActive(true);
        userRepository.save(admin);

        adminToken = login("sysadmin@resolveiq.test", "AdminPass123!");

        when(embeddingModel.embed(anyString())).thenReturn(new float[] { 0.8f, 0.2f, 0.1f });
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.getDefaultOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenReturn(
                new ChatResponse(List.of(new Generation(new AssistantMessage("""
                        Category: Database
                        Priority: HIGH
                        Reason: PostgreSQL connection failure blocks application startup.
                        Recommended Team: Platform Infrastructure
                        Suggested Action: Verify PostgreSQL service status and JDBC credentials.
                        """))))
        );
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", password
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void workflow1And2And3_EmployeeTicketCreationAdminAssignmentAndEngineerResolution() throws Exception {
        // Workflow 1: Employee registers, logs in, creates ticket, views ticket
        mockMvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Emily Employee",
                                "email", "emily@resolveiq.test",
                                "password", "EmployeePass123!"
                        ))))
                .andExpect(status().isCreated());

        String empToken = login("emily@resolveiq.test", "EmployeePass123!");

        MvcResult createTicketRes = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Spring Boot cannot connect to PostgreSQL",
                                "description", "Connection refused on port 5432 during startup",
                                "priority", "HIGH",
                                "category", "Database"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andReturn();

        long ticketId = objectMapper.readTree(createTicketRes.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(get("/api/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Spring Boot cannot connect to PostgreSQL"));

        // Wait for async AI analysis to complete
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                mockMvc.perform(get("/api/ai/tickets/" + ticketId + "/analysis")
                                .header("Authorization", "Bearer " + empToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.status").value("COMPLETED"))
                        .andExpect(jsonPath("$.category").value("Database"))
        );

        // Workflow 3: Admin creates Support Engineer, Team, Membership, gets smart recommendations, assigns ticket
        MvcResult engCreateRes = mockMvc.perform(post("/api/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Sam Support",
                                "email", "sam@resolveiq.test",
                                "password", "EngineerPass123!",
                                "role", "SUPPORT_ENGINEER"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long engineerId = objectMapper.readTree(engCreateRes.getResponse().getContentAsString())
                .get("id").asLong();

        MvcResult teamRes = mockMvc.perform(post("/api/teams")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Platform Infrastructure",
                                "description", "Database, PostgreSQL, Spring Boot"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        long teamId = objectMapper.readTree(teamRes.getResponse().getContentAsString())
                .get("id").asLong();

        mockMvc.perform(post("/api/team-memberships")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "userId", engineerId,
                                "teamId", teamId,
                                "skills", "postgresql, spring, database",
                                "maxWorkload", 8
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/assignments/smart-recommendations/" + ticketId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeId").value(engineerId));

        mockMvc.perform(post("/api/ticket-assignments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "ticketId", ticketId,
                                "teamId", teamId,
                                "assignedToId", engineerId,
                                "assignmentNote", "Assigned via smart recommendation"
                        ))))
                .andExpect(status().isCreated());

        // Workflow 2: Support Engineer logs in, views assigned ticket, updates status, resolves ticket
        String engToken = login("sam@resolveiq.test", "EngineerPass123!");

        mockMvc.perform(get("/api/tickets")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(ticketId));

        mockMvc.perform(patch("/api/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_PROGRESS"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "RESOLVED",
                                "resolutionNotes", "Restarted PostgreSQL service and verified HikariCP pool."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNotes")
                        .value("Restarted PostgreSQL service and verified HikariCP pool."));

        // Admin can delete ticket cleanly without FK constraint errors
        mockMvc.perform(delete("/api/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void workflow4_KnowledgeBaseAndRagAssistantReturnsSourcesAndHandlesOfflineAi() throws Exception {
        mockMvc.perform(post("/api/knowledge")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "PostgreSQL Startup Guide",
                                "category", "Database",
                                "source", "Platform Runbook",
                                "content", "Ensure PostgreSQL listens on port 5432 and verify DB_URL credentials."
                        ))))
                .andExpect(status().isCreated());

        when(chatModel.call(any(Prompt.class))).thenReturn(
                new ChatResponse(List.of(new Generation(new AssistantMessage(
                        "Check that PostgreSQL is listening on port 5432 (Source: PostgreSQL Startup Guide)."
                ))))
        );

        mockMvc.perform(post("/api/rag/ask")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "question", "How do I check PostgreSQL port 5432?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiAvailable").value(true))
                .andExpect(jsonPath("$.sources[0].title").value("PostgreSQL Startup Guide"));

        // When AI model becomes unavailable, RAG returns graceful fallback instead of 500
        when(chatModel.call(any(Prompt.class)))
                .thenThrow(new RuntimeException("Connection refused: Ollama offline"));

        mockMvc.perform(post("/api/rag/ask")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "question", "How do I check PostgreSQL port 5432?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aiAvailable").value(false))
                .andExpect(jsonPath("$.sources[0].title").value("PostgreSQL Startup Guide"));
    }

    @Test
    void workflow5_AiUnavailableStillSavesTicketRecordsFailureAndAllowsRetry() throws Exception {
        when(chatModel.call(any(Prompt.class)))
                .thenThrow(new RuntimeException("Ollama service unavailable on port 11434"));

        MvcResult createdRes = mockMvc.perform(post("/api/tickets")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "VPN gateway timeout",
                                "description", "Corporate VPN drops every 2 minutes"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn();

        long ticketId = objectMapper.readTree(createdRes.getResponse().getContentAsString())
                .get("id").asLong();

        // Async failure is recorded safely without losing the ticket
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                mockMvc.perform(get("/api/ai/tickets/" + ticketId + "/analysis")
                                .header("Authorization", "Bearer " + adminToken))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.status").value("FAILED"))
        );

        // AI service recovers and retry succeeds
        when(chatModel.call(any(Prompt.class))).thenReturn(
                new ChatResponse(List.of(new Generation(new AssistantMessage("""
                        Category: Network
                        Priority: HIGH
                        Reason: Repeated VPN drops disrupt remote work.
                        Recommended Team: Network & VPN
                        Suggested Action: Flush DNS and switch to secondary gateway.
                        """))))
        );

        mockMvc.perform(post("/api/ai/tickets/" + ticketId + "/retry")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.retryCount").value(1))
                .andExpect(jsonPath("$.category").value("Network"));
    }
}
