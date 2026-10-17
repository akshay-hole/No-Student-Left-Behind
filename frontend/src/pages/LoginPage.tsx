import React, { useState } from 'react';
import { 
  GraduationCap, 
  Users, 
  ShieldCheck, 
  Lock, 
  User, 
  ArrowRight, 
  Sparkles, 
  CheckCircle2, 
  BookOpen, 
  TrendingUp, 
  Compass, 
  Eye, 
  EyeOff,
  UserPlus,
  Mail,
  BadgeAlert
} from 'lucide-react';
import { useAuth, type UserRole } from '../context/AuthContext';

interface LoginPageProps {
  onLoginSuccess: () => void;
}

export const LoginPage: React.FC<LoginPageProps> = ({ onLoginSuccess }) => {
  const { login, loginWithCredentials, registerStudent } = useAuth();
  const [authMode, setAuthMode] = useState<'signin' | 'register'>('signin');
  const [selectedRole, setSelectedRole] = useState<UserRole>('STUDENT');
  const [identifier, setIdentifier] = useState('ananya');
  const [password, setPassword] = useState('password123');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  // Register Form State
  const [firstName, setFirstName] = useState('');
  const [lastName, setLastName] = useState('');
  const [regUsername, setRegUsername] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [rollNumber, setRollNumber] = useState('');
  const [branch, setBranch] = useState('Computer Science & Engineering');
  const [currentYearCode, setCurrentYearCode] = useState('TE');
  const [currentSemester, setCurrentSemester] = useState(5);

  const handleRolePresetSelect = (role: UserRole) => {
    setSelectedRole(role);
    setErrorMessage('');
    if (role === 'STUDENT') {
      setIdentifier('ananya');
      setPassword('password123');
    } else if (role === 'FACULTY') {
      setIdentifier('prof.kulkarni');
      setPassword('password123');
    } else if (role === 'ADMIN') {
      setIdentifier('admin');
      setPassword('password123');
    }
  };

  const handleQuickLogin = async (role: UserRole) => {
    setIsLoading(true);
    setErrorMessage('');
    let username = 'ananya';
    if (role === 'FACULTY') username = 'prof.kulkarni';
    if (role === 'ADMIN') username = 'admin';

    const res = await loginWithCredentials(username, 'password123');
    setIsLoading(false);
    if (res.success) {
      onLoginSuccess();
    } else {
      // Fallback to demo mode if server unreachable
      login(role);
      onLoginSuccess();
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!identifier.trim() || !password.trim()) {
      setErrorMessage('Please enter both your identifier and password.');
      return;
    }

    setIsLoading(true);
    setErrorMessage('');

    const res = await loginWithCredentials(identifier.trim(), password.trim());
    setIsLoading(false);
    if (res.success) {
      onLoginSuccess();
    } else {
      setErrorMessage(res.error || 'Invalid credentials. Please verify your username and password.');
    }
  };

  const handleRegisterSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!firstName.trim() || !lastName.trim() || !regUsername.trim() || !regEmail.trim() || !regPassword.trim() || !rollNumber.trim()) {
      setErrorMessage('Please fill in all mandatory fields.');
      return;
    }

    setIsLoading(true);
    setErrorMessage('');
    setSuccessMessage('');

    const res = await registerStudent({
      firstName: firstName.trim(),
      lastName: lastName.trim(),
      username: regUsername.trim().toLowerCase(),
      email: regEmail.trim().toLowerCase(),
      password: regPassword,
      rollNumber: rollNumber.trim().toUpperCase(),
      branch,
      currentYearCode,
      currentSemester: Number(currentSemester)
    });

    setIsLoading(false);
    if (res.success) {
      setSuccessMessage('Enrollment successful! Loading your student portal...');
      setTimeout(() => {
        onLoginSuccess();
      }, 700);
    } else {
      setErrorMessage(res.error || 'Registration failed. Username or email may already be registered.');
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
        <div className="w-full lg:w-1/2 space-y-6">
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

          {/* Quick Demo Switcher Cards */}
          <div className="pt-2">
            <div className="text-xs font-bold text-[#737775] uppercase tracking-wider mb-2">
              Select Role for 1-Click Instant Demo Access:
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
              <button
                type="button"
                onClick={() => handleQuickLogin('STUDENT')}
                className="bg-white hover:border-jit-red border border-[#E2E2DE] p-3 rounded-xl text-left transition-all hover:shadow-card group"
              >
                <div className="flex items-center justify-between mb-1.5">
                  <span className="p-1.5 rounded-md bg-jit-red-light text-jit-red group-hover:bg-jit-red group-hover:text-white transition-colors">
                    <GraduationCap className="w-3.5 h-3.5" />
                  </span>
                  <span className="text-[10px] font-semibold text-jit-red">Demo</span>
                </div>
                <div className="text-xs font-bold text-[#1E1F20]">Student View</div>
                <div className="text-[11px] text-[#737775]">Ananya (TE Comp)</div>
              </button>

              <button
                type="button"
                onClick={() => handleQuickLogin('FACULTY')}
                className="bg-white hover:border-academic-green-dark border border-[#E2E2DE] p-3 rounded-xl text-left transition-all hover:shadow-card group"
              >
                <div className="flex items-center justify-between mb-1.5">
                  <span className="p-1.5 rounded-md bg-academic-green-light text-academic-green-dark group-hover:bg-academic-green-dark group-hover:text-white transition-colors">
                    <Users className="w-3.5 h-3.5" />
                  </span>
                  <span className="text-[10px] font-semibold text-academic-green-dark">Demo</span>
                </div>
                <div className="text-xs font-bold text-[#1E1F20]">Faculty View</div>
                <div className="text-[11px] text-[#737775]">Prof. Rajiv Mehta</div>
              </button>

              <button
                type="button"
                onClick={() => handleQuickLogin('ADMIN')}
                className="bg-white hover:border-jit-red border border-[#E2E2DE] p-3 rounded-xl text-left transition-all hover:shadow-card group"
              >
                <div className="flex items-center justify-between mb-1.5">
                  <span className="p-1.5 rounded-md bg-[#E5E5E2] text-[#454746] group-hover:bg-[#1E1F20] group-hover:text-white transition-colors">
                    <ShieldCheck className="w-3.5 h-3.5" />
                  </span>
                  <span className="text-[10px] font-semibold text-[#454746]">Demo</span>
                </div>
                <div className="text-xs font-bold text-[#1E1F20]">Admin View</div>
                <div className="text-[11px] text-[#737775]">Dr. Sunita Rao</div>
              </button>
            </div>
          </div>
        </div>

        {/* Right Column: Portal Login / Register Form */}
        <div className="w-full lg:w-1/2 max-w-md">
          <div className="bg-white rounded-2xl border border-[#E2E2DE] p-6 sm:p-8 shadow-card space-y-5">
            {/* Auth Mode Toggle */}
            <div className="flex bg-[#F7F7F4] p-1 rounded-xl border border-[#E2E2DE]">
              <button
                type="button"
                onClick={() => {
                  setAuthMode('signin');
                  setErrorMessage('');
                  setSuccessMessage('');
                }}
                className={`flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold transition-all ${
                  authMode === 'signin'
                    ? 'bg-white text-jit-red shadow-xs'
                    : 'text-[#737775] hover:text-[#1E1F20]'
                }`}
              >
                <ArrowRight className="w-3.5 h-3.5" />
                Sign In
              </button>

              <button
                type="button"
                onClick={() => {
                  setAuthMode('register');
                  setErrorMessage('');
                  setSuccessMessage('');
                }}
                className={`flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold transition-all ${
                  authMode === 'register'
                    ? 'bg-white text-jit-red shadow-xs'
                    : 'text-[#737775] hover:text-[#1E1F20]'
                }`}
              >
                <UserPlus className="w-3.5 h-3.5" />
                Register Student
              </button>
            </div>

            <div>
              <h2 className="text-xl font-bold text-[#1E1F20] font-heading">
                {authMode === 'signin' ? 'Sign In to Academic Portal' : 'New Student Registration'}
              </h2>
              <p className="text-xs text-[#737775] mt-1">
                {authMode === 'signin' 
                  ? 'Enter your credentials or choose your assigned role' 
                  : 'Enroll in the longitudinal academic tracking system'}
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

            {authMode === 'signin' ? (
              <>
                {/* Role Tab Selector */}
                <div className="flex bg-[#F7F7F4] p-1 rounded-xl border border-[#E2E2DE]">
                  <button
                    type="button"
                    onClick={() => handleRolePresetSelect('STUDENT')}
                    className={`flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold transition-all ${
                      selectedRole === 'STUDENT'
                        ? 'bg-white text-jit-red shadow-xs'
                        : 'text-[#737775] hover:text-[#1E1F20]'
                    }`}
                  >
                    <GraduationCap className="w-3.5 h-3.5" />
                    Student
                  </button>

                  <button
                    type="button"
                    onClick={() => handleRolePresetSelect('FACULTY')}
                    className={`flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold transition-all ${
                      selectedRole === 'FACULTY'
                        ? 'bg-white text-academic-green-dark shadow-xs'
                        : 'text-[#737775] hover:text-[#1E1F20]'
                    }`}
                  >
                    <Users className="w-3.5 h-3.5" />
                    Faculty
                  </button>

                  <button
                    type="button"
                    onClick={() => handleRolePresetSelect('ADMIN')}
                    className={`flex-1 flex items-center justify-center gap-1.5 py-2 rounded-lg text-xs font-semibold transition-all ${
                      selectedRole === 'ADMIN'
                        ? 'bg-white text-jit-red shadow-xs'
                        : 'text-[#737775] hover:text-[#1E1F20]'
                    }`}
                  >
                    <ShieldCheck className="w-3.5 h-3.5" />
                    Admin
                  </button>
                </div>

                {/* Standard Login Form */}
                <form onSubmit={handleSubmit} className="space-y-4">
                  <div>
                    <label className="block text-xs font-medium text-[#454746] mb-1.5">
                      {selectedRole === 'STUDENT'
                        ? 'Student Roll Number or Email'
                        : selectedRole === 'FACULTY'
                        ? 'Faculty Employee ID or Email'
                        : 'Administrator Username or Email'}
                    </label>
                    <div className="relative">
                      <User className="w-4 h-4 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                      <input
                        type="text"
                        value={identifier}
                        onChange={(e) => setIdentifier(e.target.value)}
                        placeholder={
                          selectedRole === 'STUDENT'
                            ? 'e.g. 2023-AIDS-042'
                            : selectedRole === 'FACULTY'
                            ? 'e.g. EMP-0812'
                            : 'e.g. admin.affairs@jit.edu.in'
                        }
                        className="w-full bg-[#F7F7F4] hover:bg-[#E5E5E2]/50 focus:bg-white text-xs text-[#1E1F20] rounded-lg pl-9 pr-3 py-2.5 border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-all"
                      />
                    </div>
                  </div>

                  <div>
                    <div className="flex items-center justify-between mb-1.5">
                      <label className="text-xs font-medium text-[#454746]">
                        Security Password
                      </label>
                      <a href="#forgot" className="text-[11px] text-jit-red hover:underline font-medium">
                        Forgot password?
                      </a>
                    </div>
                    <div className="relative">
                      <Lock className="w-4 h-4 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                      <input
                        type={showPassword ? 'text' : 'password'}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="Enter account password"
                        className="w-full bg-[#F7F7F4] hover:bg-[#E5E5E2]/50 focus:bg-white text-xs text-[#1E1F20] rounded-lg pl-9 pr-9 py-2.5 border border-[#E2E2DE] focus:border-jit-red focus:outline-none transition-all"
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3 top-1/2 -translate-y-1/2 text-[#737775] hover:text-[#1E1F20]"
                        aria-label="Toggle password visibility"
                      >
                        {showPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                      </button>
                    </div>
                  </div>

                  <div className="flex items-center justify-between text-xs text-[#737775]">
                    <label className="flex items-center gap-2 cursor-pointer select-none">
                      <input
                        type="checkbox"
                        checked={rememberMe}
                        onChange={(e) => setRememberMe(e.target.checked)}
                        className="rounded text-jit-red focus:ring-jit-red"
                      />
                      <span>Remember this terminal</span>
                    </label>
                    <span className="text-[11px] text-academic-green-dark flex items-center gap-1 font-medium">
                      <CheckCircle2 className="w-3 h-3 text-academic-green" /> 256-bit TLS
                    </span>
                  </div>

                  <button
                    type="submit"
                    disabled={isLoading}
                    className="w-full bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold py-2.5 rounded-lg shadow-xs transition-all flex items-center justify-center gap-2 disabled:opacity-70 cursor-pointer"
                  >
                    {isLoading ? (
                      <span>Authenticating...</span>
                    ) : (
                      <>
                        <span>Sign In to {selectedRole === 'STUDENT' ? 'Student' : selectedRole === 'FACULTY' ? 'Faculty' : 'Admin'} Portal</span>
                        <ArrowRight className="w-3.5 h-3.5" />
                      </>
                    )}
                  </button>
                </form>

                <div className="pt-2 border-t border-[#E2E2DE] text-center">
                  <p className="text-[11px] text-[#737775]">
                    New student joining JIT?{' '}
                    <button
                      type="button"
                      onClick={() => setAuthMode('register')}
                      className="text-jit-red font-semibold hover:underline"
                    >
                      Register here →
                    </button>
                  </p>
                </div>
              </>
            ) : (
              /* Student Registration Form */
              <form onSubmit={handleRegisterSubmit} className="space-y-3.5 text-xs">
                <div className="grid grid-cols-2 gap-2.5">
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      First Name *
                    </label>
                    <input
                      type="text"
                      required
                      value={firstName}
                      onChange={(e) => setFirstName(e.target.value)}
                      placeholder="e.g. Rohit"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Last Name *
                    </label>
                    <input
                      type="text"
                      required
                      value={lastName}
                      onChange={(e) => setLastName(e.target.value)}
                      placeholder="e.g. Verma"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-2.5">
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Roll Number *
                    </label>
                    <input
                      type="text"
                      required
                      value={rollNumber}
                      onChange={(e) => setRollNumber(e.target.value)}
                      placeholder="e.g. 2024-COMP-088"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Username *
                    </label>
                    <input
                      type="text"
                      required
                      value={regUsername}
                      onChange={(e) => setRegUsername(e.target.value)}
                      placeholder="e.g. rohit.v"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg px-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                </div>

                <div>
                  <label className="block font-medium text-[#454746] mb-1">
                    College Email *
                  </label>
                  <div className="relative">
                    <Mail className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="email"
                      required
                      value={regEmail}
                      onChange={(e) => setRegEmail(e.target.value)}
                      placeholder="e.g. rohit.verma@jit.edu.in"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg pl-8 pr-3 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                  </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Branch *
                    </label>
                    <select
                      value={branch}
                      onChange={(e) => setBranch(e.target.value)}
                      className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2 py-2 text-xs text-[#1E1F20]"
                    >
                      <option value="Computer Science & Engineering">Computer Science</option>
                      <option value="Information Technology">Information Tech</option>
                      <option value="AI & Data Science">AI & Data Science</option>
                      <option value="Electronics & Telecommunication">Electronics (ENTC)</option>
                      <option value="Mechanical Engineering">Mechanical</option>
                    </select>
                  </div>
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Year *
                    </label>
                    <select
                      value={currentYearCode}
                      onChange={(e) => setCurrentYearCode(e.target.value)}
                      className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2 py-2 text-xs text-[#1E1F20]"
                    >
                      <option value="FE">FE (1st)</option>
                      <option value="SE">SE (2nd)</option>
                      <option value="TE">TE (3rd)</option>
                      <option value="BE">BE (4th)</option>
                    </select>
                  </div>
                  <div>
                    <label className="block font-medium text-[#454746] mb-1">
                      Semester *
                    </label>
                    <select
                      value={currentSemester}
                      onChange={(e) => setCurrentSemester(Number(e.target.value))}
                      className="w-full bg-[#F7F7F4] border border-[#E2E2DE] rounded-lg px-2 py-2 text-xs text-[#1E1F20]"
                    >
                      {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
                        <option key={sem} value={sem}>Sem {sem}</option>
                      ))}
                    </select>
                  </div>
                </div>

                <div>
                  <label className="block font-medium text-[#454746] mb-1">
                    Password *
                  </label>
                  <div className="relative">
                    <Lock className="w-3.5 h-3.5 text-[#737775] absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type={showPassword ? 'text' : 'password'}
                      required
                      value={regPassword}
                      onChange={(e) => setRegPassword(e.target.value)}
                      placeholder="Minimum 6 characters"
                      className="w-full bg-[#F7F7F4] focus:bg-white text-xs text-[#1E1F20] rounded-lg pl-8 pr-8 py-2 border border-[#E2E2DE] focus:border-jit-red focus:outline-none"
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-2.5 top-1/2 -translate-y-1/2 text-[#737775] hover:text-[#1E1F20]"
                      aria-label="Toggle password"
                    >
                      {showPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                    </button>
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={isLoading}
                  className="w-full bg-jit-red hover:bg-jit-red-hover text-white text-xs font-semibold py-2.5 rounded-lg shadow-xs transition-all flex items-center justify-center gap-2 disabled:opacity-70 cursor-pointer mt-2"
                >
                  {isLoading ? (
                    <span>Registering Account...</span>
                  ) : (
                    <>
                      <UserPlus className="w-3.5 h-3.5" />
                      <span>Complete Registration & Launch Portal</span>
                    </>
                  )}
                </button>

                <div className="pt-2 border-t border-[#E2E2DE] text-center">
                  <p className="text-[11px] text-[#737775]">
                    Already have an account?{' '}
                    <button
                      type="button"
                      onClick={() => setAuthMode('signin')}
                      className="text-jit-red font-semibold hover:underline"
                    >
                      Sign In here →
                    </button>
                  </p>
                </div>
              </form>
            )}
          </div>
        </div>
      </main>

      {/* Footer */}
      <footer className="border-t border-[#E2E2DE] bg-white py-4 px-6 text-center text-xs text-[#737775]">
        <div className="max-w-7xl mx-auto flex flex-col sm:flex-row items-center justify-between gap-2">
          <span>
            © 2026 Jawahar Institute of Technology. No Student Left Behind Project.
          </span>
          <div className="flex items-center gap-4 text-[11px]">
            <span className="hover:text-jit-red cursor-pointer">Advisory Points Policy</span>
            <span className="hover:text-jit-red cursor-pointer">Academic Privacy Policy</span>
            <span className="hover:text-jit-red cursor-pointer">Help & Guidance</span>
          </div>
        </div>
      </footer>
    </div>
  );
};
