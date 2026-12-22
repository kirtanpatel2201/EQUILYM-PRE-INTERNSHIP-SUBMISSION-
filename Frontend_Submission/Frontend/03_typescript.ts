/**
 * Topic: TypeScript
 * Sub-topics covered: Types, interfaces, classes, access modifiers, generics, imports/exports
 * Reference: https://www.typescriptlang.org/docs/handbook/intro.html
 * Duration: 1 Day
 *
 * Study notes:
 * - Prefer explicit types for public APIs and return values, and let TypeScript infer obvious locals.
 * - Use interfaces for object contracts that classes or API responses implement, and type aliases for unions/tuples.
 * - Generics let helpers and repositories stay type-safe across multiple models without falling back to `any`.
 */

// 1. BASIC TYPES, LITERAL UNIONS, TUPLES & ENUMS

export type TaskStatus = 'pending' | 'in-progress' | 'submitted' | 'graded';
export type CourseCode = 'CS301' | 'CS304' | 'CS309';

// Tuple type: fixed length and fixed element types [courseCode, credits]
export type CourseCreditPair = [code: CourseCode, credits: number];

export enum Priority {
  Low = 'LOW',
  Medium = 'MEDIUM',
  High = 'HIGH',
}

const currentTerm: string = 'Fall 2026';
const maxUploadSizeMb: number = 10;
const allowLateSubmissions: boolean = false;

// 2. INTERFACES (contracts, optional & readonly properties, inheritance)

export interface BaseEntity {
  readonly id: number;
  createdAt: Date;
}

export interface Assignment extends BaseEntity {
  title: string;
  courseCode: CourseCode;
  dueDate: string;
  status: TaskStatus;
  priority: Priority;
  score?: number; // optional because ungraded items do not have a score yet
}

// Type narrowing helper using a union return type
export function formatScore(assignment: Assignment): string {
  if (assignment.score === undefined) {
    return 'Not graded yet';
  }
  return `${assignment.score} / 100`;
}

// 3. CLASSES & ACCESS MODIFIERS (public, private, protected, readonly)

export class AcademicMember {
  // protected: accessible inside this class and subclasses
  protected department: string;

  // Parameter properties automatically declare and initialize class fields
  constructor(
    public readonly memberId: string,
    public fullName: string,
    department: string
  ) {
    this.department = department;
  }

  public describe(): string {
    return `${this.fullName} (${this.memberId}) - ${this.department}`;
  }
}

export class Student extends AcademicMember {
  // private: strictly encapsulated inside Student
  private readonly completedCourseCodes: Set<CourseCode> = new Set();

  constructor(
    memberId: string,
    fullName: string,
    department: string,
    public semester: number
  ) {
    super(memberId, fullName, department);
  }

  public markCourseCompleted(code: CourseCode): void {
    this.completedCourseCodes.add(code);
  }

  public getCompletedCourses(): CourseCode[] {
    return Array.from(this.completedCourseCodes);
  }

  public override describe(): string {
    return `${super.describe()} | Semester ${this.semester}`;
  }
}

// 4. GENERICS (generic interfaces, classes, and constrained functions)

export interface ApiEnvelope<T> {
  data: T;
  timestamp: string;
  success: boolean;
}

/**
 * In-memory generic repository. The constraint `T extends BaseEntity`
 * guarantees every stored item has a numeric `id`.
 */
export class InMemoryRepository<T extends BaseEntity> {
  private readonly items: T[] = [];

  public add(item: T): void {
    this.items.push(item);
  }

  public findById(id: number): T | undefined {
    return this.items.find((entry) => entry.id === id);
  }

  public getAll(): readonly T[] {
    return [...this.items];
  }

  public update(id: number, patch: Partial<Omit<T, 'id' | 'createdAt'>>): T | undefined {
    const index = this.items.findIndex((entry) => entry.id === id);
    if (index === -1) {
      return undefined;
    }
    const existing = this.items[index];
    if (!existing) {
      return undefined;
    }
    const updated: T = { ...existing, ...patch };
    this.items[index] = updated;
    return updated;
  }
}

// Generic helper function using keyof constraint for safe property extraction
export function pickPropertyValues<T, K extends keyof T>(
  records: readonly T[],
  key: K
): Array<T[K]> {
  return records.map((record) => record[key]);
}

// 5. EXPORTS / IMPORTS EXAMPLE
/*
  In a multi-file project, other modules consume these named and default exports like:

  import assignmentRepo, {
    Assignment,
    Priority,
    formatScore,
    pickPropertyValues,
  } from './03_typescript';
*/

const demoRepo = new InMemoryRepository<Assignment>();

demoRepo.add({
  id: 1,
  title: 'Build semantic HTML portal',
  courseCode: 'CS301',
  dueDate: '2026-12-22',
  status: 'graded',
  priority: Priority.High,
  score: 92,
  createdAt: new Date('2026-12-15'),
});

demoRepo.add({
  id: 2,
  title: 'Implement Flexbox navigation bar',
  courseCode: 'CS301',
  dueDate: '2026-12-26',
  status: 'in-progress',
  priority: Priority.Medium,
  createdAt: new Date('2026-12-18'),
});

export function buildSummary(): ApiEnvelope<{
  term: string;
  maxUploadSizeMb: number;
  allowLateSubmissions: boolean;
  titles: string[];
  firstScoreLabel: string;
  creditPair: CourseCreditPair;
}> {
  const all = demoRepo.getAll();
  const first = demoRepo.findById(1);
  return {
    success: true,
    timestamp: new Date().toISOString(),
    data: {
      term: currentTerm,
      maxUploadSizeMb,
      allowLateSubmissions,
      titles: pickPropertyValues(all, 'title'),
      firstScoreLabel: first ? formatScore(first) : 'None',
      creditPair: ['CS301', 4],
    },
  };
}

export default demoRepo;
