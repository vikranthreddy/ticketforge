export const environment = {
  /** The API Gateway. The app never calls a service directly. */
  apiUrl: 'http://localhost:8080',
  /** Must match the token's "iss" claim exactly. */
  authority: 'http://localhost:9000',
};
