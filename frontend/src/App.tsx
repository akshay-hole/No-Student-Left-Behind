import { MotionConfig } from 'motion/react';
import { Toaster } from 'sonner';
import { AuthProvider } from './context/AuthContext';
import { DashboardLayout } from './layouts/DashboardLayout';
import { ConfirmProvider } from './components/ui/ConfirmDialog';
import { TopProgressBar } from './components/ui/TopProgressBar';
import { GlobalKeyboard } from './components/ui/GlobalKeyboard';

export function App() {
  return (
    // reducedMotion="user": animations follow the operating system's "reduce motion" setting.
    <MotionConfig reducedMotion="user">
      <ConfirmProvider>
        <AuthProvider>
          <DashboardLayout />
        </AuthProvider>
      </ConfirmProvider>
      <TopProgressBar />
      <GlobalKeyboard />
      <Toaster
        position="bottom-right"
        offset={{ bottom: 76, right: 20 }}
        mobileOffset={{ bottom: 72 }}
        richColors
        closeButton
        visibleToasts={4}
        toastOptions={{
          duration: 4500,
          classNames: {
            toast: 'font-sans !rounded-xl !border-[#E2E2DE] !shadow-pop',
            title: '!text-xs !font-semibold',
            description: '!text-[11px]',
          },
        }}
      />
    </MotionConfig>
  );
}

export default App;
