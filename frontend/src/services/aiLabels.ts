/** Must match AiServiceImpl.FALLBACK_MODEL_NAME on the backend. */
export const AI_FALLBACK_MODEL_NAME = 'Rule-based fallback (AI unavailable)';

export const isAiFallback = (modelUsed?: string | null): boolean =>
  !modelUsed || modelUsed === AI_FALLBACK_MODEL_NAME;

export function questionSourceLabel(question: { source?: string | null; aiModelUsed?: string | null }) {
  switch (question.source) {
    case 'AI': return question.aiModelUsed || 'AI-generated'
    case 'FACULTY_BANK': return 'Faculty question bank'
    case 'BUILT_IN_BANK': return 'Built-in question bank'
    default: return 'Practice question'
  }
}

export const AI_ADVISORY_NOTE =
  'AI-generated and advisory only. It never changes grades; check anything important with your notes or faculty mentor.';
