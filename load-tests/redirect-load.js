import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.REDIRECT_URL || 'http://localhost:8082';
const SHORT_CODE = __ENV.SHORT_CODE || 'abc123';

export const options = {
  stages: [
    { duration: '30s', target: 50 },
    { duration: '1m', target: 200 },
    { duration: '30s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(50)<50', 'p(99)<500'],
  },
};

export default function () {
  const res = http.get(`${BASE_URL}/${SHORT_CODE}`, { redirects: 0 });
  check(res, {
    'status is 302 or 404': (r) => r.status === 302 || r.status === 404,
  });
  sleep(0.01);
}
