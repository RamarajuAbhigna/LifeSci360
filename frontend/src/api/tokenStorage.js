// Centralized JWT storage so both the axios client and AuthContext read/write
// the same place without importing each other (avoids a circular import
// between axios.js <-> AuthContext.jsx).

const ACCESS_TOKEN_KEY = 'lifesci360-access-token';
const REFRESH_TOKEN_KEY = 'lifesci360-refresh-token';

export const tokenStorage = {
  getAccessToken: () => localStorage.getItem(ACCESS_TOKEN_KEY),
  getRefreshToken: () => localStorage.getItem(REFRESH_TOKEN_KEY),

  setTokens: (token, refreshToken) => {
    localStorage.setItem(ACCESS_TOKEN_KEY, token);
    localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken);
  },

  clearTokens: () => {
    localStorage.removeItem(ACCESS_TOKEN_KEY);
    localStorage.removeItem(REFRESH_TOKEN_KEY);
  },
};
