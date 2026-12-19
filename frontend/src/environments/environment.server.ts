const webSocketProtocol = location.protocol === 'https:' ? 'wss' : 'ws';

export const environment = {
  production: true,
  apiUrl: '/api',
  wsUrl: `${webSocketProtocol}://${location.host}/api/ws`,
};
