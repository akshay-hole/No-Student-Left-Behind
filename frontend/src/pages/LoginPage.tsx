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
  EyeOff 
} from 'lucide-react';
import { useAuth, type UserRole } from '../context/AuthContext';

interface LoginPageProps {
  onLoginSuccess: () => void;
}

export const LoginPage: React.FC<LoginPageProps> = ({ onLoginSuccess }) => {
  const { login, loginWithCredentials } = useAuth();
  const [selectedRole, setSelectedRole] = useState<UserRole>('STUDENT');
  const [identifier, setIdentifier] = useState('ananya');
  const [password, setPassword] = useState('password123');
  const [showPassword, setShowPassword] = useState(false);
  const [rememberMe, setRememberMe] = useState(true);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');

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

        {/* Right Column: Portal Login Form */}
        <div className="w-full lg:w-1/2 max-w-md">
          <div className="bg-white rounded-2xl border border-[#E2E2DE] p-6 sm:p-8 shadow-card space-y-6">
            <div>
              <h2 className="text-xl font-bold text-[#1E1F20] font-heading">
                Sign In to Academic Portal
              </h2>
              <p className="text-xs text-[#737775] mt-1">
                Enter your credentials or choose your assigned role
              </p>
            </div>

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

            {errorMessage && (
              <div className="p-3 bg-jit-red-light border border-jit-red-subtle rounded-lg text-xs text-jit-red font-medium">
                {errorMessage}
              </div>
            )}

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
                Need enrollment assistance? Contact <span className="font-semibold text-[#1E1F20]">Office of Academic Affairs</span> (academics@jit.edu.in)
              </p>
            </div>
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
