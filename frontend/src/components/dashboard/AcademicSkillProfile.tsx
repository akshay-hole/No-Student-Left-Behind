import React from 'react';
import {
  Radar,
  RadarChart,
  PolarGrid,
  PolarAngleAxis,
  PolarRadiusAxis,
  ResponsiveContainer
} from 'recharts';

interface SkillItem {
  skill: string;
  studentScore: number;
  deptAverage: number | null;
  fullMark: number;
}

interface AcademicSkillProfileProps {
  skills: SkillItem[];
}

export const AcademicSkillProfile: React.FC<AcademicSkillProfileProps> = ({ skills }) => {
  const hasDeptAverage = skills.some((s) => s.deptAverage != null);
  // Format labels with percentages: e.g. "DSA\n78%"
  const chartData = skills.map((item) => ({
    ...item,
    formattedLabel: `${item.skill}\n${item.studentScore}%`,
  }));

  // Custom Tick Renderer to display skill name and percentage on two lines
  const renderPolarAngleAxis = ({ payload, x, y, cx, cy, ...rest }: any) => {
    const text: string = payload.value;
    const lines = text.split('\n');

    return (
      <text
        {...rest}
        y={y}
        x={x}
        cx={cx}
        cy={cy}
        textAnchor={x > cx ? 'start' : x < cx ? 'end' : 'middle'}
        className="text-[10px] sm:text-[11px] font-medium fill-[#454746]"
      >
        <tspan x={x} dy="-0.2em" className="font-semibold fill-[#1E1F20]">
          {lines[0]}
        </tspan>
        {lines[1] && (
          <tspan x={x} dy="1.2em" className="font-bold fill-academic-green-dark">
            {lines[1]}
          </tspan>
        )}
      </text>
    );
  };

  return (
    <div className="bg-white border border-[#E2E2DE] rounded-xl p-4 shadow-2xs flex flex-col justify-between h-full">
      <div>
        <h2 className="text-sm font-bold text-[#1E1F20] tracking-tight font-heading">
          Academic Skill Profile
        </h2>
      </div>

      {skills.length === 0 ? (
        <div className="my-auto py-10 text-center text-xs text-[#737775]">
          No marks recorded for your current semester yet. Your subject profile appears once faculty record assessment results.
        </div>
      ) : (
      <>
      <div className="w-full h-[280px] sm:h-[300px] my-auto">
        <ResponsiveContainer width="100%" height="100%">
          <RadarChart cx="50%" cy="50%" outerRadius="72%" data={chartData}>
            <PolarGrid stroke="#E5E5E2" strokeWidth={1} />
            <PolarAngleAxis
              dataKey="formattedLabel"
              tick={renderPolarAngleAxis}
            />
            <PolarRadiusAxis
              angle={30}
              domain={[0, 100]}
              tick={false}
              axisLine={false}
            />

            {/* Department Average comparison (only when real averages exist) */}
            {hasDeptAverage && (
            <Radar
              name="Department Average"
              dataKey="deptAverage"
              stroke="#A8A8A2"
              strokeWidth={1.5}
              strokeDasharray="3 3"
              fill="#D1D1CD"
              fillOpacity={0.12}
            />
            )}

            {/* Student Progress */}
            <Radar
              name="Your Progress"
              dataKey="studentScore"
              stroke="#88BD2F"
              strokeWidth={2}
              fill="#88BD2F"
              fillOpacity={0.28}
            />
          </RadarChart>
        </ResponsiveContainer>
      </div>

      {/* Legend matching Option B image */}
      <div className="flex items-center justify-center gap-6 pt-2 border-t border-[#F0F0EC] text-[11px] text-[#737775]">
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-academic-green inline-block shadow-2xs" />
          <span className="font-medium text-[#454746]">Your Progress</span>
        </div>
        {hasDeptAverage && (
        <div className="flex items-center gap-1.5">
          <span className="w-2.5 h-2.5 rounded-full bg-[#B4B4B0] inline-block shadow-2xs" />
          <span className="font-medium text-[#454746]">Department Average</span>
        </div>
        )}
      </div>
      </>
      )}
    </div>
  );
};
