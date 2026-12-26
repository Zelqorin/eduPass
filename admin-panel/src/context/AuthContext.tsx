import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import {
  getStoredToken,
  setStoredToken,
  setUnauthorizedHandler,
} from "@/lib/api-client";
import { endpoints } from "@/lib/endpoints";
import { ALLOWED_WEB_ROLES, type UserProfile, type WebRole } from "@/types/api";

interface AuthContextValue {
  user: UserProfile | null;
  webRole: WebRole | null;
  isLoading: boolean;
  isAuthenticated: boolean;
  login: (collegeId: string, password: string) => Promise<void>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function isWebRole(role: string): role is WebRole {
  return (ALLOWED_WEB_ROLES as readonly string[]).includes(role);
}

function validateInstitutionalAccount(profile: UserProfile): WebRole {
  if (!profile.is_active) {
    throw new Error(
      "This account has been deactivated. Contact your institution administrator."
    );
  }
  if (!isWebRole(profile.role)) {
    throw new Error(
      "Student accounts must use the EduPass Android app. This portal is restricted to institutional staff."
    );
  }
  return profile.role;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  const logout = useCallback(() => {
    setStoredToken(null);
    setUser(null);
  }, []);

  const refreshProfile = useCallback(async () => {
    const token = getStoredToken();
    if (!token) {
      setUser(null);
      return;
    }
    const profile = await endpoints.auth.me();
    validateInstitutionalAccount(profile);
    setUser(profile);
  }, []);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      logout();
    });
    return () => setUnauthorizedHandler(null);
  }, [logout]);

  useEffect(() => {
    let active = true;
    async function hydrate() {
      const token = getStoredToken();
      if (!token) {
        if (active) setIsLoading(false);
        return;
      }
      try {
        const profile = await endpoints.auth.me();
        validateInstitutionalAccount(profile);
        if (active) setUser(profile);
      } catch {
        setStoredToken(null);
        if (active) setUser(null);
      } finally {
        if (active) setIsLoading(false);
      }
    }
    void hydrate();
    return () => {
      active = false;
    };
  }, []);

  const login = useCallback(async (collegeId: string, password: string) => {
    const response = await endpoints.auth.login({
      college_id: collegeId.trim(),
      password,
    });
    if (!response?.access_token) {
      throw new Error("Backend login response did not include an access token.");
    }

    setStoredToken(response.access_token);
    try {
      // Always fetch authoritative profile from FastAPI (/users/me) rather than trusting client state.
      const profile = response.user ?? (await endpoints.auth.me());
      validateInstitutionalAccount(profile);
      setUser(profile);
    } catch (err) {
      setStoredToken(null);
      setUser(null);
      throw err;
    }
  }, []);

  const webRole = user && isWebRole(user.role) ? user.role : null;

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      webRole,
      isLoading,
      isAuthenticated: Boolean(user && webRole),
      login,
      logout,
      refreshProfile,
    }),
    [user, webRole, isLoading, login, logout, refreshProfile]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used inside <AuthProvider>.");
  }
  return ctx;
}
