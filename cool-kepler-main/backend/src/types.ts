export interface Question {
  id: number;
  examTags: string[];
  subject: string;
  text: string;
  options: string[];
  correctOptionIndex: number;
  rationale?: string;
}

export interface ExamCategoryMeta {
  id: string;
  questionCount: number;
  subjects: string[];
}

export interface ExamSubmissionRequest {
  userId?: string;
  selectedAnswers: Record<string, number>;
  durationSeconds?: number;
  marksPerCorrect?: number;
  negativeMarks?: number;
}

export interface ExamSubmissionRecord {
  submissionId: string;
  idempotencyKey: string;
  examId: string;
  userId: string;
  totalQuestions: number;
  correctCount: number;
  wrongCount: number;
  unattemptedCount: number;
  finalScore: number;
  maxScore: number;
  accuracyPercent: number;
  durationSeconds: number;
  submittedAt: string;
}

export interface ExamStats {
  examId: string;
  totalSubmissions: number;
  averageAccuracy: number;
}
