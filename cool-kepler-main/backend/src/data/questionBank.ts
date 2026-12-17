import fs from 'node:fs';
import path from 'node:path';
import { ExamCategoryMeta, Question } from '../types.js';

const ASSET_FOLDERS = [
  'prometric_tests',
  'prometric_100_questions',
  'prometric_50_questions',
  'rrb_ns_tests',
  'pgi_pyq_tests',
  'nclex_tests',
  'subject_wise_mock_test/msn_mock_test',
  'subject_wise_mock_test/child_health_nursing_pediatrics_mock_test',
  'subject_wise_mock_test/psychiatric_mhn_mock_test',
  'subject_wise_mock_test/psychiatric_mhn_mock_test/norcet_scenario_based_test',
  'subject_wise_mock_test/nursing_foundation_mock_test',
  'subject_wise_mock_test/community_health_nursing_mock_test',
  'subject_wise_mock_test/pharmacology_mock_test',
  'subject_wise_mock_test/anatomy_and_physiology_mock_test',
];

export class QuestionBank {
  private readonly allQuestions: Question[] = [];
  private readonly byExamId = new Map<string, Question[]>();
  private readonly serializedByExamId = new Map<string, Buffer>();
  private readonly catalogMeta: ExamCategoryMeta[] = [];
  private serializedCatalog: Buffer = Buffer.from('[]');

  constructor(assetsDir: string) {
    this.loadFromAssets(assetsDir);
    this.buildIndexes();
  }

  private loadFromAssets(assetsDir: string): void {
    if (!fs.existsSync(assetsDir)) {
      return;
    }

    const baseFile = path.join(assetsDir, 'questions.json');
    if (fs.existsSync(baseFile)) {
      this.parseAndAppend(baseFile);
    }

    for (const folder of ASSET_FOLDERS) {
      const fullFolder = path.join(assetsDir, folder);
      if (!fs.existsSync(fullFolder)) continue;

      const files = fs
        .readdirSync(fullFolder)
        .filter((f) => f.endsWith('.json'))
        .sort();

      for (const file of files) {
        this.parseAndAppend(path.join(fullFolder, file));
      }
    }
  }

  private parseAndAppend(filePath: string): void {
    try {
      const raw = fs.readFileSync(filePath, 'utf8');
      const parsed = JSON.parse(raw);
      if (!Array.isArray(parsed)) return;

      for (const item of parsed) {
        if (
          typeof item?.id === 'number' &&
          Array.isArray(item?.examTags) &&
          typeof item?.subject === 'string' &&
          typeof item?.text === 'string' &&
          Array.isArray(item?.options) &&
          typeof item?.correctOptionIndex === 'number'
        ) {
          this.allQuestions.push({
            id: item.id,
            examTags: item.examTags,
            subject: item.subject,
            text: item.text,
            options: item.options,
            correctOptionIndex: item.correctOptionIndex,
            ...(typeof item.rationale === 'string' ? { rationale: item.rationale } : {}),
          });
        }
      }
    } catch {
      // Skip malformed asset files without crashing startup
    }
  }

  private buildIndexes(): void {
    const tagMap = new Map<string, Question[]>();

    for (const q of this.allQuestions) {
      for (const tag of q.examTags) {
        let list = tagMap.get(tag);
        if (!list) {
          list = [];
          tagMap.set(tag, list);
        }
        list.push(q);
      }
    }

    for (const [examId, questions] of tagMap.entries()) {
      this.byExamId.set(examId, questions);
      this.serializedByExamId.set(
        examId,
        Buffer.from(JSON.stringify({ examId, count: questions.length, questions }))
      );

      const subjects = Array.from(new Set(questions.map((q) => q.subject)));
      this.catalogMeta.push({
        id: examId,
        questionCount: questions.length,
        subjects,
      });
    }

    // Also expose 100-question sets for PGI_CHD (PGI_CHD_SET_1..N)
    const pgiChdAll = (tagMap.get('PGI_CHD') ?? []).slice().sort((a, b) => a.id - b.id);
    for (let i = 0; i < pgiChdAll.length; i += 100) {
      const setNum = Math.floor(i / 100) + 1;
      const setId = `PGI_CHD_SET_${setNum}`;
      const chunk = pgiChdAll.slice(i, i + 100);
      this.byExamId.set(setId, chunk);
      this.serializedByExamId.set(
        setId,
        Buffer.from(JSON.stringify({ examId: setId, count: chunk.length, questions: chunk }))
      );
      this.catalogMeta.push({
        id: setId,
        questionCount: chunk.length,
        subjects: Array.from(new Set(chunk.map((q) => q.subject))),
      });
    }

    this.catalogMeta.sort((a, b) => a.id.localeCompare(b.id));
    this.serializedCatalog = Buffer.from(
      JSON.stringify({
        totalQuestions: this.allQuestions.length,
        totalExams: this.catalogMeta.length,
        exams: this.catalogMeta,
      })
    );
  }

  getTotalQuestions(): number {
    return this.allQuestions.length;
  }

  getTotalExams(): number {
    return this.catalogMeta.length;
  }

  getSerializedCatalog(): Buffer {
    return this.serializedCatalog;
  }

  getQuestionsForExam(examId: string): Question[] | null {
    if (examId === 'ALL_NO') {
      return this.allQuestions;
    }
    return this.byExamId.get(examId) ?? null;
  }

  getSerializedExamPayload(examId: string): Buffer | null {
    if (examId === 'ALL_NO') {
      return Buffer.from(
        JSON.stringify({
          examId: 'ALL_NO',
          count: this.allQuestions.length,
          questions: this.allQuestions,
        })
      );
    }
    return this.serializedByExamId.get(examId) ?? null;
  }
}
