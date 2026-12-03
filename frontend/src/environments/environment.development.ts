// Used by "ng serve". Requests to /api are forwarded to the Spring Boot app on
// localhost:8080 by proxy.conf.json, so the browser never sees a CORS problem.
export const environment = {
  production: false,
  apiUrl: '/api/v1',
};
