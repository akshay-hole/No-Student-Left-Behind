import React, { createContext, useContext, useState, useEffect } from 'react';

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
    if (user && token) {
      localStorage.setItem('nslb_user', JSON.stringify(user));
      localStorage.setItem('nslb_token', token);
    } else {
      localStorage.removeItem('nslb_user');
      localStorage.removeItem('nslb_token');
    }
  }, [user, token]);

  const loginWithCredentials = async (
    username: string,
    password: string
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await fetch('/api/v1/auth/login', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify({ username, password })
      });

      if (!response.ok) {
        let errMessage = 'Invalid username or password';
        try {
          const errData = await response.json();
          if (errData.message) errMessage = errData.message;
        } catch {
          // ignore parsing error
        }
        return { success: false, error: errMessage };
      }

      const data = await response.json();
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
        studentProfileId: data.studentProfileId
      };

      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend login request failed, checking offline mock fallback:', err);
      return { success: false, error: 'Cannot connect to server. Please verify backend is running.' };
    }
  };

  const registerStudent = async (
    data: RegisterStudentData
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await fetch('/api/v1/auth/register', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(data)
      });

      if (!response.ok) {
        let errMessage = 'Registration failed';
        try {
          const errData = await response.json();
          if (errData.message) errMessage = errData.message;
        } catch {
          // ignore parsing error
        }
        return { success: false, error: errMessage };
      }

      const resData = await response.json();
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

      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend register request failed:', err);
      return { success: false, error: 'Cannot connect to server. Please verify backend is running.' };
    }
  };

  const registerAdmin = async (
    data: RegisterAdminData
  ): Promise<{ success: boolean; error?: string; user?: AuthUser }> => {
    try {
      const response = await fetch('/api/v1/auth/register-admin', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json'
        },
        body: JSON.stringify(data)
      });

      if (!response.ok) {
        let errMessage = 'Admin registration failed';
        try {
          const errData = await response.json();
          if (errData.message) errMessage = errData.message;
        } catch {
          // ignore
        }
        return { success: false, error: errMessage };
      }

      const resData = await response.json();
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

      setToken(jwtToken);
      setUser(authUser);

      return { success: true, user: authUser };
    } catch (err: unknown) {
      console.warn('Backend register-admin request failed:', err);
      return { success: false, error: 'Cannot connect to server. Please verify backend is running.' };
    }
  };

  const login = (role: UserRole, customUser?: Partial<AuthUser>) => {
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
    setToken('demo_mock_jwt_token');
  };

  const logout = () => {
    setUser(null);
    setToken(null);
    localStorage.removeItem('nslb_user');
    localStorage.removeItem('nslb_token');
  };

  const switchRole = (role: UserRole) => {
    if (role === 'STUDENT') setUser(DEMO_STUDENT);
    else if (role === 'FACULTY') setUser(DEMO_FACULTY);
    else if (role === 'ADMIN') setUser(DEMO_ADMIN);
    else if (role === 'DEPT_ADMIN') setUser(DEMO_DEPT_ADMIN);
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
