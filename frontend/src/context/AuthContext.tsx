import React, { createContext, useContext, useState, useEffect } from 'react';
import { loginRole, staffWorkspaces, type StaffWorkspace } from '../services/staffRoles';
import apiClient, { getApiErrorMessage, setActiveWorkspace } from '../services/apiClient';

export type UserRole = 'STUDENT' | 'FACULTY' | 'ADMIN' | 'DEPT_ADMIN';

export interface AuthUser {
  id: string;
  name: string;
  initials: string;
  email: string;
  role: UserRole;
  workspaces?: StaffWorkspace[];
  facultyDepartment?: string;
  adminDepartment?: string;
  designation?: string;
  department: string;
  titleOrYear: string;
  rollOrEmpId: string;
  avatarBg?: string;
  token?: string;
  studentProfileId?: number | null;
  currentYearCode?: string;
  currentSemester?: number;
  division?: string;
  admissionYear?: number;
  academicYear?: string;
  /** Set for accounts created by staff or by CSV import: the temporary password must be replaced first. */
  passwordChangeRequired?: boolean;
}

export interface RegisterStudentData {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  rollNumber: string;
  branch: string;
  currentYearCode: string;
  currentSemester: number;
}

export interface RegisterAdminData {
  username: string;
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  department?: string;
  institutionName?: string;
  designation?: string;
  adminKey?: string;
}

interface AuthContextType {
  user: AuthUser | null;
  token: string | null;
  switchWorkspace: (role: StaffWorkspace) => void;
  loginWithCredentials: (username: string, password: string, preferred?: UserRole) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  registerStudent: (data: RegisterStudentData) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  registerAdmin: (data: RegisterAdminData) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  logout: () => void;
  changePassword: (currentPassword: string, newPassword: string) => Promise<{ success: boolean; error?: string }>;
  isAuthenticated: boolean;
  getAuthHeaders: () => Record<string, string>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

function getInitials(name: string): string {
  if (!name) return 'U';
  const parts = name.trim().split(/\s+/);
  if (parts.length === 1) return parts[0].substring(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<AuthUser | null>(() => {
    try {
      const stored = localStorage.getItem('nslb_user');
      // A cached profile is only a session when a token was cached with it.
      if (!stored || !localStorage.getItem('nslb_token')) return null;
      return JSON.parse(stored);
    } catch {
      return null;
    }
  });

  const [token, setToken] = useState<string | null>(() => {
    return localStorage.getItem('nslb_token') || null;
  });

  React.useLayoutEffect(() => {
    setActiveWorkspace(user?.role === 'FACULTY' || user?.role === 'DEPT_ADMIN' ? user.role : undefined);
    return () => setActiveWorkspace();
  }, [user?.role]);

  useEffect(() => {
    if (user) {
      localStorage.setItem('nslb_user', JSON.stringify(user));
    } else {
      localStorage.removeItem('nslb_user');
    }
  }, [user]);

  useEffect(() => {
    if (token) {
      localStorage.setItem('nslb_token', token);
    } else {
      localStorage.removeItem('nslb_token');
    }
  }, [token]);

  useEffect(() => {
    const handleUnauthorized = () => {
      setUser(null);
      setToken(null);
    };
    window.addEventListener('auth:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('auth:unauthorized', handleUnauthorized);
  }, []);

  const loginWithCredentials = async (
    username: string,
    password: string,
    preferred?: UserRole
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await apiClient.post('/auth/login', { username, password });
      const data = response.data;
      const jwtToken: string = data.token;

      const roles: string[] = Array.isArray(data.roles) ? data.roles : [];
      const role: UserRole = loginRole(roles, preferred);
      const authUser: AuthUser = {
        id: `usr_${data.userId}`,
        name: data.fullName || data.username,
        initials: getInitials(data.fullName || data.username),
        email: data.email,
        role,
        workspaces: staffWorkspaces(roles),
        facultyDepartment: data.facultyDepartment,
        adminDepartment: data.department,
        designation: data.designation,
        department: (role === 'FACULTY' ? data.facultyDepartment : data.department) || data.department || 'Academic Affairs',
        titleOrYear: data.currentYearCode ? [data.currentYearCode, data.academicYear].filter(Boolean).join(' · ')
          : role === 'DEPT_ADMIN' ? 'Department Administrator' : role === 'FACULTY' ? data.designation || 'Faculty' : 'Administrator',
        rollOrEmpId: data.rollNumber || data.employeeCode || data.username,
        avatarBg: role === 'STUDENT' ? '#353738' : role === 'FACULTY' ? '#285B36' : role === 'DEPT_ADMIN' ? '#8B1812' : '#A51E17',
        token: jwtToken,
        studentProfileId: data.studentProfileId,
        currentYearCode: data.currentYearCode,
        currentSemester: data.currentSemester,
        division: data.division,
        admissionYear: data.admissionYear,
        academicYear: data.academicYear,
        passwordChangeRequired: data.passwordChangeRequired === true
      };

      localStorage.setItem('nslb_user', JSON.stringify(authUser));
      localStorage.setItem('nslb_token', jwtToken);
      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend login request error:', err);
      const message = getApiErrorMessage(err, 'Invalid username or password');
      return { success: false, error: message };
    }
  };

  const registerStudent = async (
    data: RegisterStudentData
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await apiClient.post('/auth/register', data);
      const resData = response.data;
      const jwtToken: string = resData.token;

      const authUser: AuthUser = {
        id: `usr_${resData.userId}`,
        name: resData.fullName || resData.username,
        initials: getInitials(resData.fullName || resData.username),
        email: resData.email,
        role: 'STUDENT',
        department: resData.department || data.branch || 'Computer Science & Engineering',
        titleOrYear: resData.currentYearCode ? `${resData.currentYearCode} (2025 - 26)` : `${data.currentYearCode} (2025 - 26)`,
        rollOrEmpId: resData.rollNumber || data.rollNumber || '2024-STU-001',
        avatarBg: '#353738',
        token: jwtToken,
        studentProfileId: resData.studentProfileId
      };

      localStorage.setItem('nslb_user', JSON.stringify(authUser));
      localStorage.setItem('nslb_token', jwtToken);
      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend register request failed:', err);
      const message = getApiErrorMessage(err, 'Registration failed. Please check inputs.');
      return { success: false, error: message };
    }
  };

  const registerAdmin = async (
    data: RegisterAdminData
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await apiClient.post('/auth/register-admin', data);
      const resData = response.data;
      const jwtToken: string = resData.token;

      const authUser: AuthUser = {
        id: `usr_${resData.userId}`,
        name: resData.fullName || resData.username,
        initials: getInitials(resData.fullName || resData.username),
        email: resData.email,
        role: 'ADMIN',
        department: resData.department || 'Office of Academic Affairs',
        titleOrYear: 'Academic Administrator',
        rollOrEmpId: resData.rollNumber || 'ADM-0001',
        avatarBg: '#A51E17',
        token: jwtToken
      };

      localStorage.setItem('nslb_user', JSON.stringify(authUser));
      localStorage.setItem('nslb_token', jwtToken);
      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend admin register request failed:', err);
      const message = getApiErrorMessage(err, 'Admin registration failed.');
      return { success: false, error: message };
    }
  };

  const switchWorkspace = (role: StaffWorkspace) => {
    if (!user?.workspaces?.includes(role) || user.role === role) return;
    const teaching = role === 'FACULTY';
    const next = {
      ...user, role,
      department: (teaching ? user.facultyDepartment : user.adminDepartment) || user.department,
      titleOrYear: teaching ? user.designation || 'Faculty' : 'Department Administrator',
      avatarBg: teaching ? '#285B36' : '#8B1812',
    };
    localStorage.setItem('nslb_user', JSON.stringify(next));
    window.history.replaceState({}, '', teaching ? '/faculty/students' : '/admin/overview');
    setUser(next);
  };

  const logout = () => {
    setUser(null);
    setToken(null);
    localStorage.removeItem('nslb_user');
    localStorage.removeItem('nslb_token');
  };

  const changePassword = async (
    currentPassword: string,
    newPassword: string
  ): Promise<{ success: boolean; error?: string }> => {
    try {
      await apiClient.post('/account/password', { currentPassword, newPassword });
      setUser((prev) => (prev ? { ...prev, passwordChangeRequired: false } : prev));
      return { success: true };
    } catch (err: unknown) {
      return { success: false, error: getApiErrorMessage(err, 'Could not change your password.') };
    }
  };

  const getAuthHeaders = (): Record<string, string> => {
    if (token) {
      return { Authorization: `Bearer ${token}` };
    }
    return {};
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        switchWorkspace,
        loginWithCredentials,
        registerStudent,
        registerAdmin,
        logout,
        changePassword,
        isAuthenticated: !!user,
        getAuthHeaders
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
