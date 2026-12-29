import http from 'k6/http';
import exec from 'k6/execution';
import { sleep } from 'k6';

const API_URL = __ENV.API_URL;
const PASSWORD = __ENV.PASSWORD;
const MINUTE = 60 * 1000;
const DAY = 24 * 60 * MINUTE;

// Only requests tagged as "measure" count, the first 2 minutes are a warm-up
export const options = {
  stages: [
    { duration: '1m', target: 100 },
    { duration: '11m', target: 100 },
  ],
  thresholds: {
    'http_req_failed{phase:measure}': ['rate<0.01'],
    'http_req_duration{phase:measure}': ['p(95)<500'],
    'http_req_duration{phase:measure,name:login}': ['p(95)<500'],
    'http_req_duration{phase:measure,name:devices}': ['p(95)<500'],
    'http_req_duration{phase:measure,name:results}': ['p(95)<500'],
    'http_req_duration{phase:measure,name:metrics}': ['p(95)<500'],
    'http_req_duration{phase:measure,name:alerts}': ['p(95)<500'],
  },
};

// Every user repeats this function until the end of the test
export default function () {
  const token = login();
  if (!token) {
    sleep(5);
    return;
  }

  const [networks] = get(token, {
    networks: '/networks',
    profile: '/profile',
    notifications: '/notifications/unread-count',
  });
  const network = `/networks/${networks.json('0.id')}`;

  for (let page = 0; page < 20; page++) {
    sleep(1 + Math.random() * 4);

    const random = Math.random();
    if (random < 0.4) openMetrics(token, network);
    else if (random < 0.65) openDevices(token, network);
    else if (random < 0.9) openResults(token, network);
    else openAlerts(token, network);
  }
  sleep(1 + Math.random() * 4);
}

function login() {
  const user = { email: `load-test-${exec.vu.idInTest}@example.invalid`, password: PASSWORD };
  const response = http.post(`${API_URL}/auth/login`, JSON.stringify(user), {
    headers: { 'Content-Type': 'application/json' },
    tags: { name: 'login', phase: getPhase() },
  });
  return response.status === 200 ? response.json('token') : null;
}

function openMetrics(token, network) {
  const to = new Date();
  const from = new Date(to.getTime() - DAY);
  get(token, {
    'all-devices': `${network}/devices/all`,
    metrics: `${network}/metrics?from=${from.toISOString()}&to=${to.toISOString()}`,
    'active-alerts': `${network}/alerts/active`,
  });
}

function openDevices(token, network) {
  get(token, {
    devices: `${network}/devices?page=0&size=18`,
    'active-alerts': `${network}/alerts/active`,
  });
}

function openResults(token, network) {
  const [devices] = get(token, { 'all-devices': `${network}/devices/all` });
  const deviceNumber = Math.floor(Math.random() * 10);
  const device = `${network}/devices/${devices.json(`${deviceNumber}.id`)}`;
  const [tasks] = get(token, { tasks: `${device}/tasks` });
  get(token, { results: `${device}/tasks/${tasks.json('0.id')}/results?page=0&size=20` });
}

function openAlerts(token, network) {
  get(token, {
    'all-devices': `${network}/devices/all`,
    alerts: `${network}/alerts?page=0&size=20`,
  });
}

// Sends the requests of one page in parallel, like the browser does
function get(token, paths) {
  const requests = Object.entries(paths).map(([name, path]) => ({
    method: 'GET',
    url: API_URL + path,
    params: {
      headers: { Authorization: `Bearer ${token}` },
      tags: { name, phase: getPhase() },
    },
  }));
  return http.batch(requests);
}

function getPhase() {
  const time = exec.instance.currentTestRunDuration;
  return time >= 2 * MINUTE && time < 12 * MINUTE ? 'measure' : 'warm-up';
}
