package pl.sgorski.nethelt.webapi.security.agent;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.sgorski.nethelt.webapi.features.agent.repository.AgentRepository;
import pl.sgorski.nethelt.webapi.utils.TestAgentFactory;

@ExtendWith(MockitoExtension.class)
public class AgentPrincipalServiceTests {

  @Mock private AgentRepository agentRepository;
  @InjectMocks private AgentPrincipalService agentPrincipalService;

  @Test
  void findActivePrincipal_shouldReturnPrincipal_whenAgentIsActive() {
    var agent = TestAgentFactory.createAgentWithId(1L, 2L);
    when(agentRepository.findById(1L)).thenReturn(Optional.of(agent));

    var result = agentPrincipalService.findActivePrincipal(1L);

    assertEquals(Optional.of(new AgentPrincipal(1L, 2L)), result);
  }

  @Test
  void findActivePrincipal_shouldReturnEmpty_whenAgentIsNotActive() {
    var agent = TestAgentFactory.createAgentWithId(1L, 2L);
    agent.deactivate();
    when(agentRepository.findById(1L)).thenReturn(Optional.of(agent));

    assertTrue(agentPrincipalService.findActivePrincipal(1L).isEmpty());
  }

  @Test
  void findActivePrincipal_shouldReturnEmpty_whenAgentIsNotFound() {
    when(agentRepository.findById(1L)).thenReturn(Optional.empty());

    assertTrue(agentPrincipalService.findActivePrincipal(1L).isEmpty());
  }
}
