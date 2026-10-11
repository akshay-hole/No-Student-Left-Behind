import React from 'react';
import { TrendingUp } from 'lucide-react';
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer
} from 'recharts';
import { MOCK_ACADEMIC_PROGRESS } from '../../services/mockData';

export const ProgressView: React.FC = () => {
  const data = MOCK_ACADEMIC_PROGRESS;

  return (
    <div className="space-y-5 animate-in fade-in">
      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-lg bg-jit-red/10 text-jit-red flex items-center justify-center">
            <TrendingUp className="w-5 h-5" />
          </div>
          <div>
            <h2 className="text-lg font-bold text-[#1E1F20] font-heading">
              Longitudinal Academic Trajectory & CGPA Trends
            </h2>
            <p className="text-xs text-[#737775]">
              Continuous progress tracking from First Year (FE) to Third Year (TE), avoiding semester amnesia.
            </p>
          </div>
        </div>
      </div>

      <div className="bg-white border border-[#E2E2DE] rounded-xl p-5 shadow-2xs space-y-4">
        <h3 className="text-sm font-bold text-[#1E1F20]">Four-Year SGPA / CGPA Curve</h3>
        <div className="h-[280px] w-full">
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={data.cgpaTrend}>
              <CartesianGrid strokeDasharray="3 3" stroke="#F0F0EC" />
              <XAxis dataKey="semester" stroke="#737775" fontSize={11} />
              <YAxis domain={[6.0, 10.0]} stroke="#737775" fontSize={11} />
              <Tooltip
                contentStyle={{
                  backgroundColor: '#FFFFFF',
                  borderColor: '#E2E2DE',
                  borderRadius: '8px',
                  fontSize: '12px'
                }}
              />
              <Area
                type="monotone"
                dataKey="cgpa"
                stroke="#A51E17"
                strokeWidth={2}
                fill="#A51E17"
                fillOpacity={0.12}
                name="Actual CGPA"
              />
              <Area
                type="monotone"
                dataKey="target"
                stroke="#88BD2F"
                strokeWidth={2}
                strokeDasharray="4 4"
                fill="none"
                name="Benchmark Target"
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
};
