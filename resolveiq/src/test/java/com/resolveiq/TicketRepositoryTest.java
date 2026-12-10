package com.resolveiq;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.User;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.repository.TicketRepository;
import com.resolveiq.repository.UserRepository;

@DataJpaTest
@ActiveProfiles("test")
class TicketRepositoryTest {

    @Autowired private TicketRepository ticketRepository;
    @Autowired private UserRepository userRepository;

    @Test
    void employeeFilterIsolatesTicketsByCreatorStatusAndPriority() {
        User alice = new User();
        alice.setFullName("Alice");
        alice.setEmail("alice.repo@test.com");
        alice.setPassword("hashed");
        alice.setRole("EMPLOYEE");
        alice = userRepository.save(alice);

        User bob = new User();
        bob.setFullName("Bob");
        bob.setEmail("bob.repo@test.com");
        bob.setPassword("hashed");
        bob.setRole("EMPLOYEE");
        bob = userRepository.save(bob);

        Ticket t1 = new Ticket();
        t1.setTitle("Alice VPN Issue");
        t1.setDescription("Cannot reach gateway");
        t1.setPriority(TicketPriority.HIGH);
        t1.setStatus(TicketStatus.NEW);
        t1.setCreatedBy(alice);
        ticketRepository.save(t1);

        Ticket t2 = new Ticket();
        t2.setTitle("Bob VPN Issue");
        t2.setDescription("Cannot reach gateway");
        t2.setPriority(TicketPriority.HIGH);
        t2.setStatus(TicketStatus.NEW);
        t2.setCreatedBy(bob);
        ticketRepository.save(t2);

        Page<Ticket> aliceResults = ticketRepository.findFilteredForEmployee(
                alice.getId(), TicketStatus.NEW, TicketPriority.HIGH, "VPN", PageRequest.of(0, 10));

        assertEquals(1, aliceResults.getTotalElements());
        assertEquals("Alice VPN Issue", aliceResults.getContent().get(0).getTitle());
        assertEquals(2, ticketRepository.countUnassignedTickets());
    }
}
