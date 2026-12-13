import { LogLevel, PassedInitialConfig } from 'angular-auth-oidc-client';
import { environment } from '../../environments/environment';

/** Authorization Code + PKCE. The library creates the verifier, challenge, state and nonce, and checks the tokens. */
export const authConfig: PassedInitialConfig = {
  config: {
    authority: environment.authority,
    clientId: 'angular-spa',
    scope: 'openid profile',
    responseType: 'code',
    redirectUrl: `${window.location.origin}/callback`,
    postLogoutRedirectUri: `${window.location.origin}/`,

    // The Auth Server gives public clients no refresh token, so renew through the login session in a hidden iframe
    silentRenew: true,
    useRefreshToken: false,
    silentRenewUrl: `${window.location.origin}/silent-renew.html`,
    renewTimeBeforeTokenExpiresInSeconds: 60,

    autoUserInfo: false, // the ID token already has the username
    triggerAuthorizationResultEvent: true, // the Callback page decides where to go after login
    logLevel: LogLevel.Warn,
  },
};
