package com.resolveiq;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.resolveiq.dto.SmartAssignmentResponse;
import com.resolveiq.entity.*;
import com.resolveiq.enums.AiAnalysisStatus;
import com.resolveiq.repository.*;
import com.resolveiq.service.SmartAssignmentService;

@ExtendWith(MockitoExtension.class)
class SmartAssignmentServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private TeamMembershipRepository membershipRepository;
    @Mock private TicketAssignmentRepository assignmentRepository;
    @Mock private AiAnalysisRepository aiAnalysisRepository;

    @InjectMocks private SmartAssignmentService smartAssignmentService;

    @Test
    void recommendsBestEngineerEvenWhenAiAnalysisIsMissing() {
        Ticket ticket = new Ticket();
        ticket.setTitle("PostgreSQL connection timeout");
        ticket.setDescription("Spring Boot database pool failing on postgres port 5432");
        ticket.setCategory("Database");

        Team dbTeam = new Team();
        dbTeam.setName("Database Operations");
        dbTeam.setDescription("PostgreSQL database tuning and outages");

        User activeEngineer = new User();
        activeEngineer.setFullName("Maya DBA");
        activeEngineer.setRole("SUPPORT_ENGINEER");
        activeEngineer.setActive(true);
        setFieldId(activeEngineer, 10L);

        User inactiveEngineer = new User();
        inactiveEngineer.setFullName("Inactive Eng");
        inactiveEngineer.setRole("SUPPORT_ENGINEER");
        inactiveEngineer.setActive(false);
        setFieldId(inactiveEngineer, 11L);

        TeamMembership activeMembership = new TeamMembership();
        activeMembership.setTeam(dbTeam);
        activeMembership.setUser(activeEngineer);
        activeMembership.setSkills("postgresql, database, hikari");
        activeMembership.setMaxWorkload(10);

        TeamMembership inactiveMembership = new TeamMembership();
        inactiveMembership.setTeam(dbTeam);
        inactiveMembership.setUser(inactiveEngineer);
        inactiveMembership.setSkills("postgresql");
        inactiveMembership.setMaxWorkload(10);

        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(aiAnalysisRepository.findByTicketId(1L)).thenReturn(Optional.empty());
        when(membershipRepository.findAll()).thenReturn(List.of(activeMembership, inactiveMembership));
        when(assignmentRepository.findAll()).thenReturn(Collections.emptyList());

        List<SmartAssignmentResponse> recs = smartAssignmentService.recommendAssignments(1L);

        assertEquals(1, recs.size());
        assertEquals("Maya DBA", recs.get(0).getEmployeeName());
        assertTrue(recs.get(0).getScore() > 50.0);
        assertTrue(recs.get(0).getRecommendationReason().contains("heuristic mode"));
    }

    @Test
    void usesCompletedAiRecommendedTeamForScoring() {
        Ticket ticket = new Ticket();
        ticket.setTitle("VPN failing");
        ticket.setDescription("VPN drops continuously");

        AiAnalysis analysis = new AiAnalysis();
        analysis.setStatus(AiAnalysisStatus.COMPLETED);
        analysis.setCategory("Network");
        analysis.setRecommendedTeam("Network & VPN");

        Team networkTeam = new Team();
        networkTeam.setName("Network & VPN");
        networkTeam.setDescription("VPN and network issues");

        User netEng = new User();
        netEng.setFullName("Liam Net");
        netEng.setRole("SUPPORT_ENGINEER");
        netEng.setActive(true);
        setFieldId(netEng, 20L);

        TeamMembership m = new TeamMembership();
        m.setTeam(networkTeam);
        m.setUser(netEng);
        m.setSkills("vpn, dns, firewall");
        m.setMaxWorkload(5);

        when(ticketRepository.findById(2L)).thenReturn(Optional.of(ticket));
        when(aiAnalysisRepository.findByTicketId(2L)).thenReturn(Optional.of(analysis));
        when(membershipRepository.findAll()).thenReturn(List.of(m));
        when(assignmentRepository.findAll()).thenReturn(Collections.emptyList());

        List<SmartAssignmentResponse> recs = smartAssignmentService.recommendAssignments(2L);

        assertEquals(1, recs.size());
        assertEquals("Liam Net", recs.get(0).getEmployeeName());
        assertFalse(recs.get(0).getRecommendationReason().contains("heuristic mode"));
    }

    private void setFieldId(Object target, Long id) {
        try {
            var field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
