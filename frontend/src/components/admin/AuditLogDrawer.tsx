import React from 'react';
import { X, Shield, Clock } from 'lucide-react';
import type { SystemAuditEvent } from '../../services/mockAdminData';

interface AuditLogDrawerProps {
  isOpen: boolean;
  onClose: () => void;
  logs: SystemAuditEvent[];
}

export const AuditLogDrawer: React.FC<AuditLogDrawerProps> = ({
  isOpen,
  onClose,
  logs
}) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-hidden bg-black/40 backdrop-blur-xs flex justify-end animate-in fade-in nslb-overlay">
      <div className="w-full max-w-xl bg-white h-full shadow-2xl flex flex-col justify-between border-l border-[#E2E2DE] animate-in slide-in-from-right duration-200">
        
        {/* Drawer Header */}
        <div className="p-5 border-b border-[#E2E2DE] flex items-center justify-between bg-[#F7F7F4]">
          <div className="flex items-center gap-2.5">
            <span className="p-1.5 rounded-lg bg-jit-red text-white">
              <Shield className="w-4 h-4" />
            </span>
            <div>
              <h3 className="text-sm font-bold text-[#1E1F20] font-heading">
                System Security & Administrative Audit Trail
              </h3>
              <p className="text-[11px] text-[#737775]">
                Real-time compliance log of account changes and grading events
              </p>
            </div>
          </div>
          <button
            aria-label="Close"
            onClick={onClose}
            className="p-1.5 rounded-lg text-[#737775] hover:text-[#1E1F20] hover:bg-[#E5E5E2] transition-colors"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Audit Log Stream */}
        <div className="flex-1 overflow-y-auto p-5 space-y-3.5 text-xs">
          {logs.map((log) => (
            <div
              key={log.id}
              className="p-3.5 rounded-xl border border-[#E2E2DE] bg-[#F7F7F4]/60 hover:bg-white transition-all space-y-1.5"
            >
              <div className="flex items-center justify-between text-[11px]">
                <div className="flex items-center gap-2">
                  <span
                    className={`font-mono font-bold px-1.5 py-0.5 rounded text-[10px] ${
                      log.action === 'ACCOUNT_DEACTIVATED'
                        ? 'bg-jit-red text-white'
                        : log.action === 'USER_CREATED'
                        ? 'bg-academic-green-light text-academic-green-dark border border-academic-green/20'
                        : 'bg-[#E5E5E2] text-[#454746]'
                    }`}
                  >
                    {log.action}
                  </span>
                  <span className="font-semibold text-[#1E1F20]">{log.targetResource}</span>
                </div>
                <span className="text-[#737775] flex items-center gap-1">
                  <Clock className="w-3 h-3" />
                  {log.timestamp}
                </span>
              </div>

              <p className="text-xs text-[#454746] leading-relaxed">
                {log.details}
              </p>

              <div className="flex items-center justify-between text-[10px] text-[#737775] pt-1 border-t border-[#E2E2DE]/50">
                <span>By: <strong className="text-[#1E1F20]">{log.performedBy}</strong></span>
                <span className="font-mono text-[#737775]">IP: {log.ipAddress}</span>
              </div>
            </div>
          ))}
        </div>

        {/* Footer */}
        <div className="p-4 border-t border-[#E2E2DE] bg-[#F7F7F4] flex items-center justify-between text-[11px] text-[#737775]">
          <span>Logged into PostgreSQL `audit_logs` table</span>
          <button
            onClick={onClose}
            className="px-4 py-1.5 rounded-lg border border-[#E2E2DE] bg-white text-xs font-medium text-[#454746] hover:bg-[#F7F7F4]"
          >
            Close Audit Viewer
          </button>
        </div>
      </div>
    </div>
  );
};
