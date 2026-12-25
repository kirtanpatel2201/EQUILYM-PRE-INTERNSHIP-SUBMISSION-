/**
 * Topic: Vitest unit testing
 * Sub-topics covered: describe, it, expect, mocks, component tests, service tests and coverage
 * Reference: https://v2.vitest.dev/guide/
 * Duration: 2 Days
 *
 * Study notes:
 * - Follow the AAA pattern inside every test: Arrange (setup), Act (run code), Assert (expect).
 * - Use vi.fn() for standalone mock functions and vi.spyOn() to observe or override existing methods.
 * - Restore spies/mocks in afterEach() so tests never leak state into each other.
 * - Run coverage with: npx vitest run --coverage
 */

// Example vitest.config.ts for coverage (kept commented so this spec file stays self-contained):
//   import { defineConfig } from 'vitest/config';
//
//   export default defineConfig({
//     test: {
//       environment: 'jsdom',
//       coverage: {
//         provider: 'v8', // requires @vitest/coverage-v8
//         reporter: ['text', 'html', 'json'],
//         exclude: ['node_modules/', 'dist/', '**/*.d.ts'],
//         thresholds: { lines: 80, functions: 80, branches: 80, statements: 80 },
//       },
//     },
//   });

import { Component, Injectable, inject } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

// UNITS UNDER TEST (kept in this single file so every import resolves cleanly)
export interface GradeEntry {
  courseCode: string;
  score: number;
}

@Injectable({ providedIn: 'root' })
export class GradeCalculatorService {
  calculateAverage(entries: GradeEntry[]): number {
    if (entries.length === 0) {
      return 0;
    }
    const total = entries.reduce((sum, entry) => sum + entry.score, 0);
    return Number((total / entries.length).toFixed(2));
  }

  getStanding(average: number): 'Distinction' | 'Pass' | 'Retry' {
    if (average >= 75) {
      return 'Distinction';
    }
    return average >= 40 ? 'Pass' : 'Retry';
  }

  notifyResult(message: string, sender: (text: string) => void): void {
    sender(message);
  }
}

@Component({
  selector: 'app-grade-summary',
  standalone: true,
  template: `
    <div class="grade-box">
      <p data-testid="avg-text">Average: {{ average }}</p>
      <p data-testid="standing-text">Standing: {{ standing }}</p>
      <button type="button" (click)="recalculate()">Refresh</button>
    </div>
  `,
})
export class GradeSummaryComponent {
  private readonly calculator = inject(GradeCalculatorService);

  entries: GradeEntry[] = [
    { courseCode: 'CS301', score: 80 },
    { courseCode: 'CS304', score: 70 },
  ];

  average = this.calculator.calculateAverage(this.entries);
  standing = this.calculator.getStanding(this.average);

  recalculate(): void {
    this.average = this.calculator.calculateAverage(this.entries);
    this.standing = this.calculator.getStanding(this.average);
  }
}

// 1. SERVICE TESTS + MOCKS (describe, it, expect, vi.fn, vi.spyOn)
describe('GradeCalculatorService', () => {
  let service: GradeCalculatorService;

  beforeEach(() => {
    service = new GradeCalculatorService();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('returns 0 when no grade entries are provided', () => {
    expect(service.calculateAverage([])).toBe(0);
  });

  it('computes average rounded to two decimal places', () => {
    const avg = service.calculateAverage([
      { courseCode: 'CS301', score: 82 },
      { courseCode: 'CS304', score: 75 },
      { courseCode: 'CS309', score: 91 },
    ]);
    expect(avg).toBeCloseTo(82.67, 2);
  });

  it('maps averages to the right academic standing', () => {
    expect(service.getStanding(80)).toBe('Distinction');
    expect(service.getStanding(55)).toBe('Pass');
    expect(service.getStanding(32)).toBe('Retry');
  });

  it('calls the notification callback with vi.fn() mock', () => {
    const mockSender = vi.fn<(text: string) => void>();

    service.notifyResult('Grades published', mockSender);

    expect(mockSender).toHaveBeenCalledTimes(1);
    expect(mockSender).toHaveBeenCalledWith('Grades published');
  });

  it('supports spying and temporarily overriding methods with vi.spyOn()', () => {
    const spy = vi.spyOn(service, 'getStanding').mockReturnValueOnce('Distinction');

    expect(service.getStanding(20)).toBe('Distinction');
    expect(spy).toHaveBeenCalledWith(20);
  });
});

// 2. COMPONENT TESTS (Angular TestBed + Vitest assertions + mocked service)
describe('GradeSummaryComponent', () => {
  let fixture: ComponentFixture<GradeSummaryComponent>;
  let component: GradeSummaryComponent;
  let mockCalculator: {
    calculateAverage: ReturnType<typeof vi.fn>;
    getStanding: ReturnType<typeof vi.fn>;
  };

  beforeEach(async () => {
    mockCalculator = {
      calculateAverage: vi.fn().mockReturnValue(75),
      getStanding: vi.fn().mockReturnValue('Distinction'),
    };

    await TestBed.configureTestingModule({
      imports: [GradeSummaryComponent],
      providers: [{ provide: GradeCalculatorService, useValue: mockCalculator }],
    }).compileComponents();

    fixture = TestBed.createComponent(GradeSummaryComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders the initial average and standing from the service', () => {
    const root = fixture.nativeElement as HTMLElement;
    const avgText = root.querySelector('[data-testid="avg-text"]')?.textContent?.trim();
    const standingText = root.querySelector('[data-testid="standing-text"]')?.textContent?.trim();

    expect(avgText).toBe('Average: 75');
    expect(standingText).toBe('Standing: Distinction');
    expect(mockCalculator.calculateAverage).toHaveBeenCalledTimes(1);
  });

  it('recalculates values when the Refresh button is clicked', () => {
    mockCalculator.calculateAverage.mockReturnValue(90);
    mockCalculator.getStanding.mockReturnValue('Distinction');

    const root = fixture.nativeElement as HTMLElement;
    const button = root.querySelector('button');
    button?.click();
    fixture.detectChanges();

    expect(component.average).toBe(90);
    expect(root.querySelector('[data-testid="avg-text"]')?.textContent?.trim()).toBe('Average: 90');
    expect(mockCalculator.calculateAverage).toHaveBeenCalledTimes(2);
  });
});
