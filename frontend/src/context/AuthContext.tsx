import React, { createContext, useContext, useState, useEffect } from 'react';
import apiClient, { getApiErrorMessage } from '../services/apiClient';

export type UserRole = 'STUDENT' | 'FACULTY' | 'ADMIN' | 'DEPT_ADMIN';

export interface AuthUser {
  id: string;
  name: string;
  initials: string;
  email: string;
  role: UserRole;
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

export const DEMO_STUDENT: AuthUser = {
  id: 'usr_stu_1042',
  name: 'Ananya Sharma',
  initials: 'AS',
  email: 'ananya.sharma@jit.edu.in',
  role: 'STUDENT',
  department: 'Computer Science & Engineering',
  titleOrYear: 'TE (2025 - 26)',
  rollOrEmpId: '23CS1042',
  avatarBg: '#353738',
  studentProfileId: 1
};

export const DEMO_FACULTY: AuthUser = {
  id: 'usr_fac_0812',
  name: 'Dr. Ramesh Kulkarni',
  initials: 'RK',
  email: 'dr.kulkarni@jit.edu.in',
  role: 'FACULTY',
  department: 'Computer Engineering',
  titleOrYear: 'Associate Professor & Head of Systems',
  rollOrEmpId: 'JIT-FAC-042',
  avatarBg: '#285B36'
};

export const DEMO_ADMIN: AuthUser = {
  id: 'usr_adm_0001',
  name: 'JIT Administrator',
  initials: 'JA',
  email: 'admin@jit.edu.in',
  role: 'ADMIN',
  department: 'Office of Academic Affairs',
  titleOrYear: 'Super Administrator',
  rollOrEmpId: 'ADM-0001',
  avatarBg: '#A51E17'
};

export const DEMO_DEPT_ADMIN: AuthUser = {
  id: 'usr_deptadm_0001',
  name: 'Dr. Ramesh Kulkarni',
  initials: 'RK',
  email: 'deptadmin.comp@jit.edu.in',
  role: 'DEPT_ADMIN',
  department: 'Computer Engineering',
  titleOrYear: 'Department Administrator',
  rollOrEmpId: 'DA-COMP-01',
  avatarBg: '#8B1812'
};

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
  login: (role: UserRole, customUser?: Partial<AuthUser>) => void;
  loginWithCredentials: (username: string, password: string) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  registerStudent: (data: RegisterStudentData) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  registerAdmin: (data: RegisterAdminData) => Promise<{ success: boolean; error?: string; user?: AuthUser }>;
  logout: () => void;
  changePassword: (currentPassword: string, newPassword: string) => Promise<{ success: boolean; error?: string }>;
  switchRole: (role: UserRole) => void;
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
      return stored ? JSON.parse(stored) : null;
    } catch {
      return null;
    }
  });

  const [token, setToken] = useState<string | null>(() => {
    return localStorage.getItem('nslb_token') || null;
  });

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
    password: string
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await apiClient.post('/auth/login', { username, password });
      const data = response.data;
      const jwtToken: string = data.token;

      // Extract role
      let role: UserRole = 'STUDENT';
      if (data.roles && Array.isArray(data.roles)) {
        if (data.roles.includes('ROLE_ADMIN')) {
          role = 'ADMIN';
        } else if (data.roles.includes('ROLE_DEPT_ADMIN')) {
          role = 'DEPT_ADMIN';
        } else if (data.roles.includes('ROLE_FACULTY')) {
          role = 'FACULTY';
        }
      }

      const authUser: AuthUser = {
        id: `usr_${data.userId}`,
        name: data.fullName || data.username,
        initials: getInitials(data.fullName || data.username),
        email: data.email,
        role: role,
        department: data.department || (role === 'ADMIN' ? 'Office of Academic Affairs' : 'Computer Science & Engineering'),
        titleOrYear: data.currentYearCode ? `${data.currentYearCode} (2025 - 26)` : (role === 'DEPT_ADMIN' ? 'Department Administrator' : role === 'FACULTY' ? 'Associate Professor' : 'Super Administrator'),
        rollOrEmpId: data.rollNumber || (role === 'DEPT_ADMIN' ? 'DA-0001' : role === 'FACULTY' ? 'JIT-FAC-042' : 'ADM-0001'),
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

  const login = (role: UserRole, customUser?: Partial<AuthUser>) => {
    let username = 'ananya';
    if (role === 'FACULTY') username = 'prof.kulkarni';
    else if (role === 'ADMIN') username = 'admin';
    else if (role === 'DEPT_ADMIN') username = 'deptadmin_comp';

    // Authenticate with backend using seeded credential to obtain real JWT token
    loginWithCredentials(username, 'password123').then((res) => {
      if (!res.success) {
        let base = DEMO_STUDENT;
        if (role === 'FACULTY') base = DEMO_FACULTY;
        if (role === 'ADMIN') base = DEMO_ADMIN;
        if (role === 'DEPT_ADMIN') base = DEMO_DEPT_ADMIN;

        const loggedInUser: AuthUser = {
          ...base,
          ...customUser,
          role
        };
        setUser(loggedInUser);
      }
    });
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

  const switchRole = (role: UserRole) => {
    let username = 'ananya';
    if (role === 'FACULTY') username = 'prof.kulkarni';
    else if (role === 'ADMIN') username = 'admin';
    else if (role === 'DEPT_ADMIN') username = 'deptadmin_comp';

    loginWithCredentials(username, 'password123');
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
        login,
        loginWithCredentials,
        registerStudent,
        registerAdmin,
        logout,
        changePassword,
        switchRole,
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
