import React, { useState } from 'react';
import { 
  GraduationCap, 
  Users, 
  ShieldCheck, 
  Lock, 
  ArrowRight, 
  ArrowLeft,
  Sparkles, 
  CheckCircle2, 
  BookOpen, 
  TrendingUp, 
  Compass, 
  Eye, 
  EyeOff,
  Mail,
  BadgeAlert,
  Building2
} from 'lucide-react';
import { useAuth, type UserRole } from '../context/AuthContext';
import { AnimatePresence, motion } from 'motion/react';

interface LoginPageProps {
  onLoginSuccess: () => void;
}

export const LoginPage: React.FC<LoginPageProps> = ({ onLoginSuccess }) => {
  const { loginWithCredentials, registerAdmin } = useAuth();
  const [portalMode, setPortalMode] = useState<'select_role' | 'login' | 'register_admin'>('select_role');
  const [selectedRole, setSelectedRole] = useState<UserRole>('STUDENT');
  const [identifier, setIdentifier] = useState('ananya');
  const [password, setPassword] = useState('password123');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  // Register Admin Form State
  const [adminFirstName, setAdminFirstName] = useState('');
  const [adminLastName, setAdminLastName] = useState('');
  const [adminUsername, setAdminUsername] = useState('');
  const [adminEmail, setAdminEmail] = useState('');
  const [adminPassword, setAdminPassword] = useState('');
  const [institutionName, setInstitutionName] = useState('Jawahar Institute of Technology');
  const [designation, setDesignation] = useState('Dean Academic Affairs');

  const handleSelectRole = (role: UserRole) => {
    setSelectedRole(role);
    setErrorMessage('');
    setSuccessMessage('');
    if (role === 'STUDENT') {
      setIdentifier('ananya');
      setPassword('password123');
    } else if (role === 'FACULTY') {
      setIdentifier('prof.kulkarni');
      setPassword('password123');
    } else if (role === 'ADMIN') {
      setIdentifier('admin');
      setPassword('password123');
    } else if (role === 'DEPT_ADMIN') {
      setIdentifier('deptadmin_comp');
      setPassword('password123');
    }
    setPortalMode('login');
  };

  const handleQuickFillAccount = (userIdentifier: string) => {
    setIdentifier(userIdentifier);
    setPassword('password123');
    setSuccessMessage(`Loaded ${userIdentifier}. Click Sign In to authenticate.`);
    setTimeout(() => setSuccessMessage(''), 2500);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!identifier.trim() || !password.trim()) {
      setErrorMessage('Please enter both your identifier and password.');
      return;
    }

    setIsLoading(true);
    setErrorMessage('');

    const res = await loginWithCredentials(identifier.trim(), password.trim(), selectedRole);
    setIsLoading(false);
    if (res.success) {
      onLoginSuccess();
    } else {
      setErrorMessage(res.error || 'Authentication failed. Please verify your credentials against the institutional database.');
    }
  };

  const handleAdminRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!adminFirstName.trim() || !adminLastName.trim() || !adminUsername.trim() || !adminEmail.trim() || !adminPassword.trim()) {
      setErrorMessage('Please fill in all mandatory administrator fields.');
      return;
    }

    setIsLoading(true);
    setErrorMessage('');
    setSuccessMessage('');

    const res = await registerAdmin({
      firstName: adminFirstName.trim(),
      lastName: adminLastName.trim(),
      username: adminUsername.trim().toLowerCase(),
      email: adminEmail.trim().toLowerCase(),
      password: adminPassword,
      institutionName: institutionName.trim(),
      designation: designation.trim()
    });

    setIsLoading(false);
    if (res.success) {
      setSuccessMessage('Administrator provisioned in database! Launching Admin Console...');
      setTimeout(() => {
        onLoginSuccess();
      }, 700);
    } else {
      setErrorMessage(res.error || 'Admin registration failed. Username or email may already be registered.');
    }
  };

  return (
    <div className="min-h-screen bg-[#F7F7F4] flex flex-col justify-between font-sans selection:bg-jit-red/10 selection:text-jit-red">
      {/* Top Header */}
      <header className="border-b border-[#E2E2DE] bg-white/70 backdrop-blur-md px-6 py-4 sticky top-0 z-20">
        <div className="max-w-7xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="text-jit-red font-black tracking-tight text-3xl font-heading">
              JIT
            </div>
            <div className="border-l border-[#C8C8C4] pl-3 flex flex-col justify-center">
              <span className="text-xs tracking-wider font-bold text-[#1E1F20] leading-tight uppercase font-heading">
                Jawahar Institute of Technology
              </span>
              <span className="text-[10px] tracking-widest text-[#737775] font-medium uppercase">
                Academic Excellence & Engineering Portals
              </span>
            </div>
          </div>

          <div className="hidden md:flex items-center gap-2 text-xs text-[#737775] bg-[#E5E5E2]/50 px-3 py-1.5 rounded-full border border-[#E2E2DE]">
            <Sparkles className="w-3.5 h-3.5 text-jit-red" />
            <span className="font-medium text-[#454746]">Four-Year Longitudinal Academic Tracking System</span>
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 max-w-7xl w-full mx-auto p-4 md:p-8 lg:p-12 flex flex-col lg:flex-row items-center justify-center gap-8 lg:gap-16">
        
        {/* Left Column: System Narrative & Value Proposition */}
        <motion.div
          className="w-full lg:w-1/2 space-y-6"
          initial={{ opacity: 0, y: 16 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.55, ease: [0.16, 1, 0.3, 1] }}
        >
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-jit-red-light border border-jit-red/20 text-jit-red text-xs font-semibold">
            <span className="w-2 h-2 rounded-full bg-jit-red animate-pulse" />
            No Student Left Behind
          </div>

          <h1 className="text-3xl md:text-4xl lg:text-5xl font-extrabold text-[#1E1F20] font-heading tracking-tight leading-[1.15]">
            Bridging First-Year Fundamentals to <span className="text-jit-red">Final-Year Employability</span>
          </h1>

          <p className="text-sm md:text-base text-[#454746] leading-relaxed">
            Eliminating institutional <em>Academic Amnesia</em>. A continuous four-year memory connecting 
            subject diagnostics, daily syllabus micro-tasks, advisory performance points, and evidence-based career guidance.
          </p>

          {/* Quick Pillar Grid */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2">
            <div className="bg-white border border-[#E2E2DE] p-3.5 rounded-xl shadow-card flex items-start gap-3">
              <div className="p-2 bg-jit-red-light text-jit-red rounded-lg mt-0.5">
                <BookOpen className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-xs font-bold text-[#1E1F20]">Longitudinal Memory</h2>
                <p className="text-[11px] text-[#737775] leading-normal">
                  Continuous record from FE to BE that never resets at semester end.
                </p>
              </div>
            </div>

            <div className="bg-white border border-[#E2E2DE] p-3.5 rounded-xl shadow-card flex items-start gap-3">
              <div className="p-2 bg-academic-green-light text-academic-green-dark rounded-lg mt-0.5">
                <TrendingUp className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-xs font-bold text-[#1E1F20]">Topic-Level Diagnostics</h2>
                <p className="text-[11px] text-[#737775] leading-normal">
                  Pinpointing exact conceptual gaps rather than relying on aggregate marks.
                </p>
              </div>
            </div>

            <div className="bg-white border border-[#E2E2DE] p-3.5 rounded-xl shadow-card flex items-start gap-3">
              <div className="p-2 bg-[#E5E5E2] text-[#454746] rounded-lg mt-0.5">
                <Sparkles className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-xs font-bold text-[#1E1F20]">Advisory Points Loop</h2>
                <p className="text-[11px] text-[#737775] leading-normal">
                  Earned via micro-tasks and retesting; strictly separate from official grades.
                </p>
              </div>
            </div>

            <div className="bg-white border border-[#E2E2DE] p-3.5 rounded-xl shadow-card flex items-start gap-3">
              <div className="p-2 bg-jit-red-light text-jit-red rounded-lg mt-0.5">
                <Compass className="w-4 h-4" />
              </div>
              <div>
                <h2 className="text-xs font-bold text-[#1E1F20]">Evidence-Based Career</h2>
                <p className="text-[11px] text-[#737775] leading-normal">
                  Synthesizing four years of strengths and persistent gaps for BE pathing.
                </p>
              </div>
            </div>
          </div>
        </motion.div>

        {/* Right Column: Portal Gateway */}
        <motion.div
          className="w-full lg:w-1/2 max-w-md"
          initial={{ opacity: 0, y: 24, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          transition={{ duration: 0.55, delay: 0.12, ease: [0.16, 1, 0.3, 1] }}
        >
          <div className="bg-white rounded-2xl border border-[#E2E2DE] p-6 sm:p-8 shadow-card overflow-hidden">
            {/* Each step slides in: role -> sign in -> first admin setup */}
            <AnimatePresence mode="wait" initial={false}>
            <motion.div
              key={portalMode}
              className="space-y-5"
              initial={{ opacity: 0, x: 24 }}
              animate={{ opacity: 1, x: 0 }}
              exit={{ opacity: 0, x: -24 }}
              transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
            >
            
            {/* STEP 1: SELECT ROLE PORTAL */}
            {portalMode === 'select_role' && (
              <div className="space-y-4">
                <div>
                  <h2 className="text-xl font-bold text-[#1E1F20] font-heading">
                    Select Academic Portal
                  </h2>
                  <p className="text-xs text-[#737775] mt-1">
                    Choose your institutional role to enter your dedicated login workspace:
                  </p>
                </div>

                <div className="space-y-3 pt-1">
                  {/* Option 1: Student */}
                  <button
                    type="button"
                    onClick={() => handleSelectRole('STUDENT')}
                    className="w-full text-left p-4 rounded-xl border border-[#E2E2DE] hover:border-jit-red bg-white hover:bg-jit-red-light/30 transition-all hover:shadow-card group cursor-pointer flex items-center justify-between"
                  >
                    <div className="flex items-center gap-3.5">
                      <div className="w-11 h-11 rounded-xl bg-jit-red-light text-jit-red flex items-center justify-center group-hover:bg-jit-red group-hover:text-white transition-colors shadow-2xs">
                        <GraduationCap className="w-6 h-6" />
                      </div>
                      <div>
                        <div className="text-sm font-bold text-[#1E1F20] group-hover:text-jit-red transition-colors flex items-center gap-2">
                          <span>Login as Student</span>
                          <span className="text-[10px] font-semibold text-jit-red bg-jit-red-light px-2 py-0.5 rounded-full">Scholar</span>
                        </div>
                        <p className="text-xs text-[#737775] mt-0.5">
                          Access micro-tasks, diagnostic drills, topics & transcript
                        </p>
                      </div>
                    </div>
                    <ArrowRight className="w-4 h-4 text-[#737775] group-hover:text-jit-red group-hover:translate-x-1 transition-all shrink-0 ml-2" />
                  </button>

                  {/* Option 2: Faculty */}
                  <button
                    type="button"
                    onClick={() => handleSelectRole('FACULTY')}
                    className="w-full text-left p-4 rounded-xl border border-[#E2E2DE] hover:border-academic-green-dark bg-white hover:bg-academic-green-light/30 transition-all hover:shadow-card group cursor-pointer flex items-center justify-between"
                  >
                    <div className="flex items-center gap-3.5">
                      <div className="w-11 h-11 rounded-xl bg-academic-green-light text-academic-green-dark flex items-center justify-center group-hover:bg-academic-green-dark group-hover:text-white transition-colors shadow-2xs">
                        <Users className="w-6 h-6" />
                      </div>
                      <div>
                        <div className="text-sm font-bold text-[#1E1F20] group-hover:text-academic-green-dark transition-colors flex items-center gap-2">
                          <span>Login as Faculty</span>
                          <span className="text-[10px] font-semibold text-academic-green-dark bg-academic-green-light px-2 py-0.5 rounded-full">Mentor</span>
                        </div>
                        <p className="text-xs text-[#737775] mt-0.5">
                          Track cohort diagnostics, at-risk alerts & schedule clinics
                        </p>
                      </div>
                    </div>
                    <ArrowRight className="w-4 h-4 text-[#737775] group-hover:text-academic-green-dark group-hover:translate-x-1 transition-all shrink-0 ml-2" />
                  </button>

                  {/* Option 3: Admin */}
                  <button
                    type="button"
                    onClick={() => handleSelectRole('ADMIN')}
                    className="w-full text-left p-4 rounded-xl border border-[#E2E2DE] hover:border-[#1E1F20] bg-white hover:bg-[#F7F7F4] transition-all hover:shadow-card group cursor-pointer flex items-center justify-between"
                  >
                    <div className="flex items-center gap-3.5">
                      <div className="w-11 h-11 rounded-xl bg-[#E5E5E2] text-[#1E1F20] flex items-center justify-center group-hover:bg-[#1E1F20] group-hover:text-white transition-colors shadow-2xs">
                        <ShieldCheck className="w-6 h-6" />
                      </div>
                      <div>
                        <div className="text-sm font-bold text-[#1E1F20] flex items-center gap-2">
                          <span>Login as Administrator</span>
                          <span className="text-[10px] font-semibold text-[#1E1F20] bg-[#E5E5E2] px-2 py-0.5 rounded-full">Admin</span>
                        </div>
                        <p className="text-xs text-[#737775] mt-0.5">
                          Manage departments, provision faculty & enroll students
                        </p>
                      </div>
                    </div>
                    <ArrowRight className="w-4 h-4 text-[#737775] group-hover:text-[#1E1F20] group-hover:translate-x-1 transition-all shrink-0 ml-2" />
                  </button>

                  {/* Option 4: Department Admin */}
                  <button
                    type="button"
                    onClick={() => handleSelectRole('DEPT_ADMIN')}
                    className="w-full text-left p-4 rounded-xl border border-[#E2E2DE] hover:border-[#8B1812] bg-white hover:bg-[#8B1812]/5 transition-all hover:shadow-card group cursor-pointer flex items-center justify-between"
                  >
                    <div className="flex items-center gap-3.5">
                      <div className="w-11 h-11 rounded-xl bg-[#8B1812]/10 text-[#8B1812] flex items-center justify-center group-hover:bg-[#8B1812] group-hover:text-white transition-colors shadow-2xs">
                        <Building2 className="w-6 h-6" />
                      </div>
                      <div>
                        <div className="text-sm font-bold text-[#1E1F20] group-hover:text-[#8B1812] transition-colors flex items-center gap-2">
                          <span>Login as Department Admin</span>
                          <span className="text-[10px] font-semibold text-[#8B1812] bg-[#8B1812]/10 px-2 py-0.5 rounded-full">Dept Scope</span>
                        </div>
                        <p className="text-xs text-[#737775] mt-0.5">
                          Department curriculum, assessment schemes & faculty governance
                        </p>
                      </div>
                    </div>
                    <ArrowRight className="w-4 h-4 text-[#737775] group-hover:text-[#8B1812] group-hover:translate-x-1 transition-all shrink-0 ml-2" />
                  </button>
                </div>

                {/* Admin Setup Link */}
                <div className="pt-3 border-t border-[#E2E2DE] text-center">
                  <button
                    type="button"
                    onClick={() => {
                      setErrorMessage('');
                      setSuccessMessage('');
                      setPortalMode('register_admin');
                    }}
                    className="text-xs text-[#737775] hover:text-jit-red font-medium transition-colors cursor-pointer"
                  >
                    Deploying new college instance? <span className="underline font-semibold">Provision Initial Administrator</span>
                  </button>
                </div>
              </div>
            )}

            {/* STEP 2: DEDICATED LOGIN FORM */}
            {portalMode === 'login' && (
              <form onSubmit={handleSubmit} className="space-y-4">
                <div className="flex items-center justify-between">
                  <button
                    type="button"
                    onClick={() => {
                      setErrorMessage('');
                      setSuccessMessage('');
                      setPortalMode('select_role');
                    }}
                    className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#737775] hover:text-jit-red transition-colors cursor-pointer"
                  >
                    <ArrowLeft className="w-3.5 h-3.5" />
                    <span>Choose Different Portal</span>
                  </button>

                  <span className={`text-[10px] font-bold uppercase tracking-wider px-2.5 py-0.5 rounded-full border ${
                    selectedRole === 'STUDENT'
                      ? 'bg-jit-red-light text-jit-red border-jit-red/20'
                      : selectedRole === 'FACULTY'
                      ? 'bg-academic-green-light text-academic-green-dark border-academic-green-dark/20'
                      : 'bg-[#E5E5E2] text-[#1E1F20] border-[#C8C8C4]'
                  }`}>
                    {selectedRole === 'STUDENT' ? 'Student Portal' : selectedRole === 'FACULTY' ? 'Faculty Portal' : 'Admin Console'}
                  </span>
                </div>

                <div>
                  <h2 className="text-xl font-bold text-[#1E1F20] font-heading">
                    {selectedRole === 'STUDENT'
                      ? 'Sign In to Student Portal'
                      : selectedRole === 'FACULTY'
                      ? 'Faculty Mentor Authentication'
                      : 'Institution Administrator Sign In'}
                  </h2>
                  <p className="text-xs text-[#737775] mt-1">
                    {selectedRole === 'STUDENT'
                      ? 'Enter your Roll Number or Username to access diagnostics & longitudinal profile.'
                      : selectedRole === 'FACULTY'
                      ? 'Enter your Faculty Employee Code or Username to access authorized cohort data.'
                      : 'Authenticate with administrative credentials to manage institutional operations.'}
                  </p>
                </div>

                {errorMessage && (
                  <div className="p-3 bg-jit-red-light border border-jit-red-subtle rounded-lg text-xs text-jit-red font-medium flex items-center gap-2">
                    <BadgeAlert className="w-4 h-4 shrink-0" />
                    <span>{errorMessage}</span>
                  </div>
                )}

                {successMessage && (
                  <div className="p-3 bg-academic-green-light border border-academic-green-subtle rounded-lg text-xs text-academic-green-dark font-medium flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 shrink-0" />
                    <span>{successMessage}</span>
                  </div>
                )}

                {/* Identifier Input */}
                <div className="space-y-1.5">
                  <label className="block text-xs font-bold text-[#454746] uppercase tracking-wider">
                    {selectedRole === 'STUDENT' ? 'Roll Number / Username' : selectedRole === 'FACULTY' ? 'Employee Code / Username' : 'Administrator Username'}
                  </label>
                  <div className="relative">
                    <div className="w-4 h-4 text-[#737775] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none">
                      {selectedRole === 'STUDENT' ? <GraduationCap className="w-4 h-4" /> : selectedRole === 'FACULTY' ? <Users className="w-4 h-4" /> : <ShieldCheck className="w-4 h-4" />}
                    </div>
                    <input
                      type="text"
                      required
                      value={identifier}
                      onChange={(e) => setIdentifier(e.target.value)}
                      placeholder={
                        selectedRole === 'STUDENT'
                          ? 'e.g. ananya or akshay_h or 25RO1001'
                          : selectedRole === 'FACULTY'
                          ? 'e.g. prof.kulkarni or prof.joshi'
                          : 'e.g. admin'
                      }
                      className="w-full bg-[#F7F7F4] hover:bg-white focus:bg-white text-xs text-[#1E1F20] font-medium placeholder-[#A8A8A2] rounded-xl pl-10 pr-4 py-2.5 border border-[#E2E2DE] focus:border-jit-red focus:outline-none focus:ring-1 focus:ring-jit-red transition-all"
                    />
                  </div>
                </div>

                {/* Password Input */}
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between">
                    <label className="block text-xs font-bold text-[#454746] uppercase tracking-wider">
                      Password
                    </label>
                    <span className="text-[11px] text-[#737775]">Default: password123</span>
                  </div>
                  <div className="relative">
                    <Lock className="w-4 h-4 text-[#737775] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type={showPassword ? 'text' : 'password'}
                      required
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder="••••••••••••"
                      className="w-full bg-[#F7F7F4] hover:bg-white focus:bg-white text-xs text-[#1E1F20] font-medium placeholder-[#A8A8A2] rounded-xl pl-10 pr-10 py-2.5 border border-[#E2E2DE] focus:border-jit-red focus:outline-none focus:ring-1 focus:ring-jit-red transition-all"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3 top-1/2 -translate-y-1/2 text-[#737775] hover:text-[#1E1F20] focus:outline-none cursor-pointer"
                    >
                      {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                </div>

                {/* Remember Me */}
                <div className="flex items-center justify-between text-xs pt-1">
                  <label className="flex items-center gap-2 cursor-pointer text-[#454746]">
                    <input
                      type="checkbox"
                      checked={rememberMe}
                      onChange={(e) => setRememberMe(e.target.checked)}
                      className="rounded border-[#E2E2DE] text-jit-red focus:ring-jit-red"
                    />
                    <span>Remember institutional session</span>
                  </label>
                  <span className="text-[11px] text-academic-green-dark font-medium">PostgreSQL Connected</span>
                </div>

                {/* Submit Button */}
                <button
                  type="submit"
                  disabled={isLoading}
                  className="w-full py-3 px-4 rounded-xl text-xs font-bold uppercase tracking-wider text-white bg-jit-red hover:bg-jit-red-hover active:scale-[0.99] transition-all shadow-md hover:shadow-lg disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2 cursor-pointer"
                >
                  {isLoading ? (
                    <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  ) : (
                    <>
                      <span>
                        {selectedRole === 'STUDENT' ? 'Sign In as Student' : selectedRole === 'FACULTY' ? 'Sign In as Faculty' : 'Sign In as Administrator'}
                      </span>
                      <ArrowRight className="w-4 h-4" />
                    </>
                  )}
                </button>

                {/* Quick-Fill Helper for Seeded Accounts */}
                <div className="pt-2 border-t border-[#E2E2DE]">
                  <div className="text-[10px] font-bold text-[#737775] uppercase tracking-wider mb-1.5">
                    Pre-Seeded {selectedRole} Accounts:
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {selectedRole === 'STUDENT' && (
                      <>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('ananya')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-jit-red-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-jit-red transition-colors"
                        >
                          ananya (TE Comp)
                        </button>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('akshay_h')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-jit-red-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-jit-red transition-colors"
                        >
                          akshay_h (FE Robo)
                        </button>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('rohit_v')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-jit-red-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-jit-red transition-colors"
                        >
                          rohit_v (SE Comp)
                        </button>
                      </>
                    )}

                    {selectedRole === 'FACULTY' && (
                      <>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('prof.kulkarni')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-academic-green-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-academic-green-dark transition-colors"
                        >
                          prof.kulkarni (Comp HOD)
                        </button>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('prof.joshi')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-academic-green-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-academic-green-dark transition-colors"
                        >
                          prof.joshi (Robo Lead)
                        </button>
                        <button
                          type="button"
                          onClick={() => handleQuickFillAccount('prof.sharma')}
                          className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-academic-green-light border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] hover:text-academic-green-dark transition-colors"
                        >
                          prof.sharma (IT HOD)
                        </button>
                      </>
                    )}

                    {selectedRole === 'ADMIN' && (
                      <button
                        type="button"
                        onClick={() => handleQuickFillAccount('admin')}
                        className="px-2 py-1 rounded-md bg-[#F7F7F4] hover:bg-[#E5E5E2] border border-[#E2E2DE] text-[11px] font-medium text-[#1E1F20] transition-colors"
                      >
                        admin (JIT Administrator)
                      </button>
                    )}
                  </div>
                </div>
              </form>
            )}

            {/* STEP 3: INITIAL ADMIN PROVISIONING FORM */}
            {portalMode === 'register_admin' && (
              <form onSubmit={handleAdminRegisterSubmit} className="space-y-4">
                <button
                  type="button"
                  onClick={() => {
                    setErrorMessage('');
                    setSuccessMessage('');
                    setPortalMode('select_role');
                  }}
                  className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#737775] hover:text-jit-red transition-colors cursor-pointer"
                >
                  <ArrowLeft className="w-3.5 h-3.5" />
                  <span>Back to Role Selection</span>
                </button>

                <div>
                  <h2 className="text-xl font-bold text-[#1E1F20] font-heading">
                    Provision Institution Administrator
                  </h2>
                  <p className="text-xs text-[#737775] mt-1">
                    Onboard institutional authority to manage departments, faculties, and students.
                  </p>
                </div>

                {errorMessage && (
                  <div className="p-3 bg-jit-red-light border border-jit-red-subtle rounded-lg text-xs text-jit-red font-medium flex items-center gap-2">
                    <BadgeAlert className="w-4 h-4 shrink-0" />
                    <span>{errorMessage}</span>
                  </div>
                )}

                <div className="grid grid-cols-2 gap-3">
                  <div className="space-y-1">
                    <label className="block text-[11px] font-bold text-[#454746]">First Name</label>
                    <input
                      type="text"
                      required
                      value={adminFirstName}
                      onChange={(e) => setAdminFirstName(e.target.value)}
                      placeholder="e.g. Rajesh"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                  <div className="space-y-1">
                    <label className="block text-[11px] font-bold text-[#454746]">Last Name</label>
                    <input
                      type="text"
                      required
                      value={adminLastName}
                      onChange={(e) => setAdminLastName(e.target.value)}
                      placeholder="e.g. Deshmukh"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <label className="block text-[11px] font-bold text-[#454746]">Admin Username</label>
                  <input
                    type="text"
                    required
                    value={adminUsername}
                    onChange={(e) => setAdminUsername(e.target.value)}
                    placeholder="e.g. rajesh_admin"
                    className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <div className="space-y-1">
                  <label className="block text-[11px] font-bold text-[#454746]">Official Email</label>
                  <div className="relative">
                    <Mail className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="email"
                      required
                      value={adminEmail}
                      onChange={(e) => setAdminEmail(e.target.value)}
                      placeholder="e.g. admin@jit.edu.in"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg pl-9 pr-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                </div>

                <div className="space-y-1">
                  <label className="block text-[11px] font-bold text-[#454746]">Password</label>
                  <input
                    type="password"
                    required
                    value={adminPassword}
                    onChange={(e) => setAdminPassword(e.target.value)}
                    placeholder="Minimum 6 characters"
                    className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <div className="space-y-1">
                  <label className="block text-[11px] font-bold text-[#454746]">Institution Name</label>
                  <input
                    type="text"
                    required
                    value={institutionName}
                    onChange={(e) => setInstitutionName(e.target.value)}
                    className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <div className="space-y-1">
                  <label className="block text-[11px] font-bold text-[#454746]">Designation / Title</label>
                  <input
                    type="text"
                    required
                    value={designation}
                    onChange={(e) => setDesignation(e.target.value)}
                    placeholder="e.g. Dean Academic Affairs"
                    className="w-full bg-[#F7F7F4] focus:bg-white text-xs rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                  />
                </div>

                <button
                  type="submit"
                  disabled={isLoading}
                  className="w-full py-2.5 px-4 rounded-xl text-xs font-bold uppercase tracking-wider text-white bg-jit-red hover:bg-jit-red-hover transition-all shadow-md disabled:opacity-50 flex items-center justify-center gap-2 cursor-pointer"
                >
                  {isLoading ? (
                    <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  ) : (
                    <>
                      <span>Complete Administrator Setup</span>
                      <ArrowRight className="w-4 h-4" />
                    </>
                  )}
                </button>
              </form>
            )}

            </motion.div>
            </AnimatePresence>
          </div>
        </motion.div>
      </main>

      {/* Footer */}
      <footer className="border-t border-[#E2E2DE] bg-white/50 backdrop-blur-xs py-4 px-6 text-center text-xs text-[#737775]">
        <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>&copy; 2026 Jawahar Institute of Technology. Longitudinal Memory System.</span>
          <div className="flex items-center gap-4 text-[11px]">
            <span>Continuous Evaluation Loop</span>
            <span>•</span>
            <span>Outcome-Based Education</span>
            <span>•</span>
            <span className="text-academic-green-dark font-medium">PostgreSQL Live Data Mode</span>
          </div>
        </div>
      </footer>
    </div>
  );
};
