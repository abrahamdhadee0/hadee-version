import crypto from 'node:crypto';
import { CacheClient } from '../cache/multiTierCache.js';
import { AppConfig } from '../config.js';

export interface GeneratedMcqItem {
  number: number;
  question: string;
  options: string[];
  correctIndex: number;
  correctOptionLetter: string;
  detailedRationale: string;
  whyOthersIncorrect: string[];
  importantExamPoints: string;
  clinicalApplication: string;
  reference: string;
  subject: string;
  difficulty: string;
  format: string;
}

export interface SolveMcqResponse {
  question: string;
  options: string[];
  correctOptionLetter: string;
  correctIndex: number;
  detailedRationale: string;
  whyOthersIncorrect: string[];
  conceptualExplanation: string;
  importantExamPoints: string;
  clinicalCorrelation: string;
  reference: string;
  isAmbiguous: boolean;
  ambiguityNote: string;
}

export interface ScanQuestionsResponse {
  unclearImage: boolean;
  clarificationMessage: string;
  detectedVisualElements: string[];
  questions: GeneratedMcqItem[];
}

export interface ResearchSource {
  title: string;
  url: string;
  snippet: string;
  publishedDate?: string;
}

export interface LiveResearchResponse {
  query: string;
  summary: string;
  clinicalRecommendations: string;
  uncertaintiesOrConflicts: string;
  sources: ResearchSource[];
  searchGrounded: boolean;
}

export interface SavedAiQuestion {
  id: string;
  userPhone: string;
  subject: string;
  question: string;
  options: string[];
  correctIndex: number;
  detailedRationale: string;
  whyOthersIncorrect: string[];
  importantExamPoints: string;
  clinicalApplication: string;
  reference: string;
  createdAt: string;
}

export type AiServiceResult<T> =
  | { ok: true; data: T; cached: boolean; modelUsed: string; remainingQuota: number }
  | { ok: false; status: number; errorCode: string; error: string };

const AI_CACHE_TTL_MS = 60 * 60 * 1000; // 1 hour
const QUOTA_TTL_MS = 24 * 60 * 60 * 1000; // 24 hours

export class AiService {
  private failureCount = 0;
  private circuitOpenUntilMs = 0;
  private readonly savedQuestionsByUser = new Map<string, SavedAiQuestion[]>();

  constructor(
    private readonly config: AppConfig,
    private readonly cache: CacheClient
  ) {}

  isGeminiConfigured(): boolean {
    return Boolean(this.config.geminiApiKey && this.config.geminiApiKey.trim().length > 0);
  }

  isGoogleSearchConfigured(): boolean {
    return this.isGeminiConfigured() || Boolean(this.config.googleSearchApiKey && this.config.googleSearchCx);
  }

  async getRemainingQuota(userPhone: string): Promise<number> {
    const dayKey = new Date().toISOString().slice(0, 10);
    const key = `ai:quota:${userPhone}:${dayKey}`;
    const raw = await this.cache.get(key);
    const used = raw ? parseInt(raw, 10) || 0 : 0;
    return Math.max(0, this.config.aiDailyQuota - used);
  }

  private async consumeQuota(userPhone: string): Promise<{ allowed: boolean; remaining: number }> {
    const dayKey = new Date().toISOString().slice(0, 10);
    const key = `ai:quota:${userPhone}:${dayKey}`;
    const used = await this.cache.incrWithExpiry(key, QUOTA_TTL_MS);
    if (used > this.config.aiDailyQuota) {
      return { allowed: false, remaining: 0 };
    }
    return { allowed: true, remaining: Math.max(0, this.config.aiDailyQuota - used) };
  }

  private hashKey(prefix: string, payload: unknown): string {
    const hash = crypto.createHash('sha256').update(JSON.stringify(payload)).digest('hex');
    return `ai:cache:${prefix}:${hash}`;
  }

  private checkCircuit(): boolean {
    if (this.circuitOpenUntilMs > Date.now()) {
      return false;
    }
    return true;
  }

  private recordSuccess(): void {
    this.failureCount = 0;
    this.circuitOpenUntilMs = 0;
  }

  private recordFailure(): void {
    this.failureCount += 1;
    if (this.failureCount >= 5) {
      this.circuitOpenUntilMs = Date.now() + 30_000; // 30s circuit breaker
    }
  }

  private async callGemini(params: {
    model: string;
    systemInstruction: string;
    parts: Array<{ text?: string; inline_data?: { mime_type: string; data: string } }>;
    jsonMode?: boolean;
    useGoogleSearch?: boolean;
  }): Promise<{ ok: true; text: string; groundingChunks: any[] } | { ok: false; status: number; errorCode: string; error: string }> {
    if (!this.isGeminiConfigured()) {
      return {
        ok: false,
        status: 503,
        errorCode: 'AI_NOT_CONFIGURED',
        error:
          'Gemini AI is not configured on the server. Set GEMINI_API_KEY in the backend environment variables to activate AI features.',
      };
    }

    if (!this.checkCircuit()) {
      return {
        ok: false,
        status: 503,
        errorCode: 'AI_CIRCUIT_OPEN',
        error: 'AI service is temporarily recovering from upstream errors. Please retry in a few seconds.',
      };
    }

    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
      params.model
    )}:generateContent?key=${encodeURIComponent(this.config.geminiApiKey!)}`;

    const body: Record<string, unknown> = {
      system_instruction: {
        parts: [{ text: params.systemInstruction }],
      },
      contents: [
        {
          role: 'user',
          parts: params.parts,
        },
      ],
      generationConfig: {
        temperature: params.jsonMode ? 0.3 : 0.5,
        ...(params.jsonMode ? { responseMimeType: 'application/json' } : {}),
      },
    };

    if (params.useGoogleSearch) {
      body.tools = [{ google_search: {} }];
    }

    let lastError = 'Upstream AI request failed';
    for (let attempt = 0; attempt < 3; attempt++) {
      try {
        const controller = new AbortController();
        const timeout = setTimeout(() => controller.abort(), 35_000);
        const res = await fetch(endpoint, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(body),
          signal: controller.signal,
        });
        clearTimeout(timeout);

        if (!res.ok) {
          const errText = await res.text();
          lastError = `Gemini API error (${res.status}): ${errText.slice(0, 200)}`;
          if (res.status === 429 || res.status >= 500) {
            await new Promise((r) => setTimeout(r, 300 * (attempt + 1)));
            continue;
          }
          this.recordFailure();
          return { ok: false, status: 502, errorCode: 'AI_UPSTREAM_ERROR', error: lastError };
        }

        const json = (await res.json()) as any;
        const candidate = json?.candidates?.[0];
        const textParts = (candidate?.content?.parts || [])
          .map((p: any) => p?.text || '')
          .filter(Boolean)
          .join('\n');

        const groundingChunks = candidate?.groundingMetadata?.groundingChunks || [];
        this.recordSuccess();
        return { ok: true, text: textParts, groundingChunks };
      } catch (err: any) {
        lastError = err?.message || 'Network error calling Gemini API';
        await new Promise((r) => setTimeout(r, 300 * (attempt + 1)));
      }
    }

    this.recordFailure();
    return { ok: false, status: 502, errorCode: 'AI_UPSTREAM_ERROR', error: lastError };
  }

  async generateMcqs(
    userPhone: string,
    input: {
      subject?: string;
      topic: string;
      subtopic?: string;
      count?: number;
      difficulty?: string;
      examType?: string;
      format?: string;
      includeRationales?: boolean;
      includeReferences?: boolean;
      customInstructions?: string;
    }
  ): Promise<AiServiceResult<{ questions: GeneratedMcqItem[] }>> {
    const topic = (input.topic || '').trim();
    if (!topic) {
      return { ok: false, status: 400, errorCode: 'INVALID_INPUT', error: 'Topic or prompt is required.' };
    }

    const count = Math.min(Math.max(Number(input.count) || 5, 1), 100);
    const difficulty = input.difficulty || 'Moderate';
    const examType = input.examType || 'NORCET / AIIMS Nursing Officer';
    const format = input.format || 'Scenario-based MCQs';
    const subject = input.subject || 'Nursing & Medical Sciences';
    const includeRationales = input.includeRationales !== false;
    const includeReferences = input.includeReferences !== false;

    const cacheKey = this.hashKey('gen', {
      subject,
      topic,
      subtopic: input.subtopic || '',
      count,
      difficulty,
      examType,
      format,
      includeRationales,
      includeReferences,
      customInstructions: input.customInstructions || '',
    });

    const cached = await this.cache.get(cacheKey);
    if (cached) {
      const remaining = await this.getRemainingQuota(userPhone);
      return {
        ok: true,
        data: JSON.parse(cached),
        cached: true,
        modelUsed: 'cache',
        remainingQuota: remaining,
      };
    }

    const quota = await this.consumeQuota(userPhone);
    if (!quota.allowed) {
      return {
        ok: false,
        status: 429,
        errorCode: 'QUOTA_EXCEEDED',
        error: 'Daily AI usage limit reached. Please try again tomorrow or contact admin to upgrade your quota.',
      };
    }

    const usePro = difficulty === 'Difficult' || difficulty === 'Expert' || count > 20;
    const model = usePro ? this.config.geminiProModel : this.config.geminiFastModel;

    const systemInstruction = `You are a senior nursing & medical educator and clinical exam item writer for ${examType}.
Generate scientifically accurate, non-duplicate, unambiguous MCQs.
Never invent fake textbook page numbers or fake research citations. If a specific guideline/textbook is referenced, cite real recognized sources (e.g., Brunner & Suddarth's Textbook of Medical-Surgical Nursing, WHO, AHA, CDC, INC).
Return ONLY valid JSON matching this schema:
{
  "questions": [
    {
      "number": 1,
      "question": "string",
      "options": ["Option A text", "Option B text", "Option C text", "Option D text"],
      "correctIndex": 0,
      "correctOptionLetter": "A",
      "detailedRationale": "string",
      "whyOthersIncorrect": ["A. ...", "B. ...", "C. ...", "D. ..."],
      "importantExamPoints": "string",
      "clinicalApplication": "string",
      "reference": "string",
      "subject": "string",
      "difficulty": "string",
      "format": "string"
    }
  ]
}`;

    const prompt = `Generate exactly ${count} ${difficulty} ${format} on Subject: "${subject}", Topic: "${topic}"${
      input.subtopic ? `, Subtopic: "${input.subtopic}"` : ''
    } for ${examType}.
Include 4 distinct options per question.
Include detailed rationales: ${includeRationales}.
Include references: ${includeReferences}.
${input.customInstructions ? `Custom instructions: ${input.customInstructions}` : ''}`;

    const aiRes = await this.callGemini({
      model,
      systemInstruction,
      parts: [{ text: prompt }],
      jsonMode: true,
    });

    if (!aiRes.ok) return aiRes;

    try {
      const parsed = JSON.parse(aiRes.text) as { questions: GeneratedMcqItem[] };
      if (!Array.isArray(parsed.questions)) {
        throw new Error('Malformed questions array');
      }
      await this.cache.set(cacheKey, JSON.stringify(parsed), AI_CACHE_TTL_MS);
      return {
        ok: true,
        data: parsed,
        cached: false,
        modelUsed: model,
        remainingQuota: quota.remaining,
      };
    } catch {
      return {
        ok: false,
        status: 502,
        errorCode: 'AI_PARSE_ERROR',
        error: 'AI returned an unexpected format. Please retry.',
      };
    }
  }

  async solveMcq(
    userPhone: string,
    input: { questionText: string; context?: string }
  ): Promise<AiServiceResult<SolveMcqResponse>> {
    const questionText = (input.questionText || '').trim();
    if (!questionText) {
      return { ok: false, status: 400, errorCode: 'INVALID_INPUT', error: 'Please paste an MCQ to solve.' };
    }

    const cacheKey = this.hashKey('solve', { questionText, context: input.context || '' });
    const cached = await this.cache.get(cacheKey);
    if (cached) {
      const remaining = await this.getRemainingQuota(userPhone);
      return {
        ok: true,
        data: JSON.parse(cached),
        cached: true,
        modelUsed: 'cache',
        remainingQuota: remaining,
      };
    }

    const quota = await this.consumeQuota(userPhone);
    if (!quota.allowed) {
      return {
        ok: false,
        status: 429,
        errorCode: 'QUOTA_EXCEEDED',
        error: 'Daily AI usage limit reached.',
      };
    }

    const model = this.config.geminiProModel;
    const systemInstruction = `You are an expert clinical nursing & medical MCQ solver.
Analyze the question and all options carefully. If the question is ambiguous, outdated, incomplete, or has multiple defensible answers, set isAmbiguous=true and explain clearly in ambiguityNote rather than inventing certainty.
Never fabricate citations or page numbers.
Return ONLY valid JSON matching:
{
  "question": "string",
  "options": ["A...", "B...", "C...", "D..."],
  "correctOptionLetter": "A|B|C|D",
  "correctIndex": 0,
  "detailedRationale": "string",
  "whyOthersIncorrect": ["A. ...", "B. ...", "C. ...", "D. ..."],
  "conceptualExplanation": "string",
  "importantExamPoints": "string",
  "clinicalCorrelation": "string",
  "reference": "string",
  "isAmbiguous": false,
  "ambiguityNote": ""
}`;

    const aiRes = await this.callGemini({
      model,
      systemInstruction,
      parts: [
        {
          text: `Solve this MCQ with full clinical rationale:\n\n${questionText}${
            input.context ? `\n\nAdditional context: ${input.context}` : ''
          }`,
        },
      ],
      jsonMode: true,
    });

    if (!aiRes.ok) return aiRes;

    try {
      const parsed = JSON.parse(aiRes.text) as SolveMcqResponse;
      await this.cache.set(cacheKey, JSON.stringify(parsed), AI_CACHE_TTL_MS);
      return {
        ok: true,
        data: parsed,
        cached: false,
        modelUsed: model,
        remainingQuota: quota.remaining,
      };
    } catch {
      return {
        ok: false,
        status: 502,
        errorCode: 'AI_PARSE_ERROR',
        error: 'Could not parse AI rationale response. Please retry.',
      };
    }
  }

  async scanQuestions(
    userPhone: string,
    input: {
      imageBase64?: string;
      mimeType?: string;
      documentText?: string;
      instructions?: string;
    }
  ): Promise<AiServiceResult<ScanQuestionsResponse>> {
    if (!input.imageBase64 && !input.documentText?.trim()) {
      return {
        ok: false,
        status: 400,
        errorCode: 'INVALID_INPUT',
        error: 'Provide an image (camera/gallery) or document text to scan.',
      };
    }

    const quota = await this.consumeQuota(userPhone);
    if (!quota.allowed) {
      return {
        ok: false,
        status: 429,
        errorCode: 'QUOTA_EXCEEDED',
        error: 'Daily AI usage limit reached.',
      };
    }

    const model = this.config.geminiFastModel;
    const systemInstruction = `You are a vision-capable medical & nursing question paper scanner and solver.
1. Extract all questions and answer options from the image or document, preserving original question numbering.
2. Detect any diagrams, ECGs, clinical images, charts, or tables and interpret them visually.
3. Solve each question with accurate answers and detailed rationales.
4. CRITICAL: If the image is blurry, cropped, or illegible, DO NOT fabricate text. Set unclearImage=true and provide a clear message asking the user to capture it again.
Return ONLY valid JSON matching:
{
  "unclearImage": false,
  "clarificationMessage": "",
  "detectedVisualElements": ["string"],
  "questions": [
    {
      "number": 1,
      "question": "string",
      "options": ["A", "B", "C", "D"],
      "correctIndex": 0,
      "correctOptionLetter": "A",
      "detailedRationale": "string",
      "whyOthersIncorrect": ["A. ...", "B. ...", "C. ...", "D. ..."],
      "importantExamPoints": "string",
      "clinicalApplication": "string",
      "reference": "string",
      "subject": "Scanned",
      "difficulty": "Moderate",
      "format": "Scanned"
    }
  ]
}`;

    const parts: Array<{ text?: string; inline_data?: { mime_type: string; data: string } }> = [];
    if (input.imageBase64) {
      parts.push({
        inline_data: {
          mime_type: input.mimeType || 'image/jpeg',
          data: input.imageBase64,
        },
      });
    }
    parts.push({
      text: `${input.instructions || 'Extract all MCQs, preserve numbering, analyze any visual diagrams/ECGs, and solve each with detailed rationales.'}${
        input.documentText ? `\n\nExtracted Document Text:\n${input.documentText}` : ''
      }`,
    });

    const aiRes = await this.callGemini({
      model,
      systemInstruction,
      parts,
      jsonMode: true,
    });

    if (!aiRes.ok) return aiRes;

    try {
      const parsed = JSON.parse(aiRes.text) as ScanQuestionsResponse;
      return {
        ok: true,
        data: parsed,
        cached: false,
        modelUsed: model,
        remainingQuota: quota.remaining,
      };
    } catch {
      return {
        ok: false,
        status: 502,
        errorCode: 'AI_PARSE_ERROR',
        error: 'Could not parse scanned questions response.',
      };
    }
  }

  async liveResearch(
    userPhone: string,
    input: { query: string; focus?: string }
  ): Promise<AiServiceResult<LiveResearchResponse>> {
    const query = (input.query || '').trim();
    if (!query) {
      return { ok: false, status: 400, errorCode: 'INVALID_INPUT', error: 'Research query is required.' };
    }

    const cacheKey = this.hashKey('research', { query, focus: input.focus || '' });
    const cached = await this.cache.get(cacheKey);
    if (cached) {
      const remaining = await this.getRemainingQuota(userPhone);
      return {
        ok: true,
        data: JSON.parse(cached),
        cached: true,
        modelUsed: 'cache',
        remainingQuota: remaining,
      };
    }

    const quota = await this.consumeQuota(userPhone);
    if (!quota.allowed) {
      return {
        ok: false,
        status: 429,
        errorCode: 'QUOTA_EXCEEDED',
        error: 'Daily AI usage limit reached.',
      };
    }

    const model = this.config.geminiFastModel;
    const systemInstruction = `You are a medical & nursing live research assistant.
Prioritize authoritative sources: WHO, CDC, NIH, government health departments, official clinical guidelines, and peer-reviewed journals.
Clearly distinguish established facts, clinical recommendations, and uncertain or conflicting evidence.
Do not invent URLs or publication dates. Only cite sources returned by search grounding.`;

    const aiRes = await this.callGemini({
      model,
      systemInstruction,
      parts: [
        {
          text: `Research query${input.focus ? ` (Focus: ${input.focus})` : ''}: ${query}\n\nProvide:\n1. Clear Summary\n2. Clinical / Exam Recommendations\n3. Any Uncertainties or Conflicting Evidence`,
        },
      ],
      jsonMode: false,
      useGoogleSearch: true,
    });

    if (!aiRes.ok) return aiRes;

    const sources: ResearchSource[] = [];
    for (const chunk of aiRes.groundingChunks) {
      if (chunk?.web?.uri) {
        sources.push({
          title: chunk.web.title || chunk.web.uri,
          url: chunk.web.uri,
          snippet: '',
        });
      }
    }

    const result: LiveResearchResponse = {
      query,
      summary: aiRes.text,
      clinicalRecommendations: '',
      uncertaintiesOrConflicts: '',
      sources,
      searchGrounded: sources.length > 0,
    };

    await this.cache.set(cacheKey, JSON.stringify(result), AI_CACHE_TTL_MS);
    return {
      ok: true,
      data: result,
      cached: false,
      modelUsed: model,
      remainingQuota: quota.remaining,
    };
  }

  async chat(
    userPhone: string,
    input: { message: string; history?: Array<{ role: string; text: string }> }
  ): Promise<AiServiceResult<{ reply: string }>> {
    const message = (input.message || '').trim();
    if (!message) {
      return { ok: false, status: 400, errorCode: 'INVALID_INPUT', error: 'Message cannot be empty.' };
    }

    const quota = await this.consumeQuota(userPhone);
    if (!quota.allowed) {
      return {
        ok: false,
        status: 429,
        errorCode: 'QUOTA_EXCEEDED',
        error: 'Daily AI usage limit reached.',
      };
    }

    const model = this.config.geminiFastModel;
    const historyContext = (input.history || [])
      .slice(-6)
      .map((h) => `${h.role.toUpperCase()}: ${h.text}`)
      .join('\n');

    const systemInstruction = `You are AI Nursing Assistant, an intelligent study companion for NORCET, AIIMS, RRB Nursing Officer, PGI, NCLEX, Prometric, NEET, and medical/nursing competitive exams.
Be concise, structured, accurate, and evidence-based. Never fabricate textbook citations.`;

    const aiRes = await this.callGemini({
      model,
      systemInstruction,
      parts: [
        {
          text: historyContext ? `Recent conversation:\n${historyContext}\n\nUSER: ${message}` : message,
        },
      ],
      jsonMode: false,
    });

    if (!aiRes.ok) return aiRes;

    return {
      ok: true,
      data: { reply: aiRes.text },
      cached: false,
      modelUsed: model,
      remainingQuota: quota.remaining,
    };
  }

  async listSavedQuestions(userPhone: string): Promise<SavedAiQuestion[]> {
    const mem = this.savedQuestionsByUser.get(userPhone);
    if (mem) return mem;
    const cached = await this.cache.get(`ai:saved:${userPhone}`);
    if (cached) {
      const parsed = JSON.parse(cached) as SavedAiQuestion[];
      this.savedQuestionsByUser.set(userPhone, parsed);
      return parsed;
    }
    return [];
  }

  async saveQuestion(
    userPhone: string,
    item: Omit<SavedAiQuestion, 'id' | 'userPhone' | 'createdAt'>
  ): Promise<SavedAiQuestion> {
    const existing = await this.listSavedQuestions(userPhone);
    const saved: SavedAiQuestion = {
      ...item,
      id: crypto.randomUUID(),
      userPhone,
      createdAt: new Date().toISOString(),
    };
    const updated = [saved, ...existing].slice(0, 200);
    this.savedQuestionsByUser.set(userPhone, updated);
    await this.cache.set(`ai:saved:${userPhone}`, JSON.stringify(updated), 30 * 24 * 60 * 60 * 1000);
    return saved;
  }

  async deleteSavedQuestion(userPhone: string, id: string): Promise<boolean> {
    const existing = await this.listSavedQuestions(userPhone);
    const updated = existing.filter((q) => q.id !== id);
    if (updated.length === existing.length) return false;
    this.savedQuestionsByUser.set(userPhone, updated);
    await this.cache.set(`ai:saved:${userPhone}`, JSON.stringify(updated), 30 * 24 * 60 * 60 * 1000);
    return true;
  }
}
