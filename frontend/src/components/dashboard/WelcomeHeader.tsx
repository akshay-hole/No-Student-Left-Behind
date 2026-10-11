import React from 'react';
import { Calendar } from 'lucide-react';

interface WelcomeHeaderProps {
  name: string;
  dateStr: string;
}

export const WelcomeHeader: React.FC<WelcomeHeaderProps> = ({ name, dateStr }) => {
  return (
    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-2">
      <div>
        <h1 className="text-2xl font-bold text-[#1E1F20] tracking-tight font-heading">
          Welcome back, {name}!
        </h1>
        <p className="text-xs text-[#737775] mt-0.5">
          Track. Improve. Grow. — Your academic journey, all in one place.
        </p>
      </div>

      <div className="flex items-center gap-2 self-start sm:self-auto bg-white border border-[#E2E2DE] px-3 py-1.5 rounded-lg shadow-2xs">
        <Calendar className="w-3.5 h-3.5 text-[#737775]" />
        <span className="text-[11px] font-semibold text-[#454746] tracking-wider uppercase">
          {dateStr}
        </span>
      </div>
    </div>
  );
};
