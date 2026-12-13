package pl.sgorski.nethelt.webapi.security.agent;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import pl.sgorski.nethelt.webapi.config.cache.CacheNames;
import pl.sgorski.nethelt.webapi.features.agent.domain.Agent;
import pl.sgorski.nethelt.webapi.features.agent.repository.AgentRepository;

@Service
@RequiredArgsConstructor
public class AgentPrincipalService {

  private final AgentRepository agentRepository;

  @Cacheable(cacheNames = CacheNames.AGENT_PRINCIPALS, unless = "#result == null")
  public Optional<AgentPrincipal> findActivePrincipal(Long agentId) {
    return agentRepository
        .findById(agentId)
        .filter(Agent::isActive)
        .map(agent -> new AgentPrincipal(agentId, agent.getNetwork().getId()));
  }
}
