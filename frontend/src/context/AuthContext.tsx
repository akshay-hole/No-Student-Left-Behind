import React, { createContext, useContext, useState } from 'react';

export type UserRole = 'STUDENT' | 'FACULTY' | 'ADMIN';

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
}

export const DEMO_STUDENT: AuthUser = {
  id: 'usr_stu_1042',
  name: 'Ananya Sharma',
  initials: 'AS',
  email: 'ananya.sharma@jit.edu.in',
  role: 'STUDENT',
  department: 'BE Computer Engineering',
  titleOrYear: 'TE (2025 - 26)',
  rollOrEmpId: '2023-AIDS-042',
  avatarBg: '#353738'
};

export const DEMO_FACULTY: AuthUser = {
  id: 'usr_fac_0812',
  name: 'Prof. Rajiv Mehta',
  initials: 'RM',
  email: 'rajiv.mehta@jit.edu.in',
  role: 'FACULTY',
  department: 'Department of Computer Engineering',
  titleOrYear: 'Associate Professor & Class Advisor',
  rollOrEmpId: 'EMP-0812',
  avatarBg: '#285B36'
};

export const DEMO_ADMIN: AuthUser = {
  id: 'usr_adm_0001',
  name: 'Dr. Sunita Rao',
  initials: 'SR',
  email: 'admin.affairs@jit.edu.in',
  role: 'ADMIN',
  department: 'Office of Academic Affairs',
  titleOrYear: 'Super Administrator',
  rollOrEmpId: 'ADM-0001',
  avatarBg: '#A51E17'
};

interface AuthContextType {
  user: AuthUser | null;
  login: (role: UserRole, customUser?: Partial<AuthUser>) => void;
  logout: () => void;
  switchRole: (role: UserRole) => void;
  isAuthenticated: boolean;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  // Always start as null so opening the URL lands directly on the Login Page
  const [user, setUser] = useState<AuthUser | null>(null);

  const login = (role: UserRole, customUser?: Partial<AuthUser>) => {
    let base = DEMO_STUDENT;
    if (role === 'FACULTY') base = DEMO_FACULTY;
    if (role === 'ADMIN') base = DEMO_ADMIN;

    const loggedInUser: AuthUser = {
      ...base,
      ...customUser,
      role
    };
    setUser(loggedInUser);
  };

  const logout = () => {
    setUser(null);
  };

  const switchRole = (role: UserRole) => {
    if (role === 'STUDENT') setUser(DEMO_STUDENT);
    else if (role === 'FACULTY') setUser(DEMO_FACULTY);
    else if (role === 'ADMIN') setUser(DEMO_ADMIN);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        login,
        logout,
        switchRole,
        isAuthenticated: !!user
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
