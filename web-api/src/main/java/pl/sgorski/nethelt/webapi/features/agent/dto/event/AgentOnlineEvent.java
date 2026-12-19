package pl.sgorski.nethelt.webapi.features.agent.dto.event;

public record AgentOnlineEvent(Long userId, Long networkId, String networkName, String agentName) {}
