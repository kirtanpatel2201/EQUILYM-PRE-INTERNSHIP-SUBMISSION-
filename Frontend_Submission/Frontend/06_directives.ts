/**
 * Topic: Directives
 * Sub-topics covered: Structural directives, attribute directives, ngClass, ngStyle
 * References:
 *   - https://v17.angular.io/guide/attribute-directives
 *   - https://v17.angular.io/guide/structural-directives
 * Duration: 1 Day
 *
 * Study notes:
 * - Attribute directives change the look or behavior of an existing element (e.g., ngClass, ngStyle, custom highlight).
 * - Structural directives add or remove elements from the DOM (e.g., *ngIf, *ngFor, or a custom structural directive).
 * - Angular 17 also offers built-in control flow (@if, @for) alongside classic structural directives.
 */

import {
  Component,
  Directive,
  ElementRef,
  HostListener,
  Input,
  TemplateRef,
  ViewContainerRef,
  inject,
} from '@angular/core';
import { CommonModule } from '@angular/common';

export interface GradeRecord {
  id: number;
  subject: string;
  marks: number;
  isUrgent: boolean;
}

// 1. CUSTOM ATTRIBUTE DIRECTIVE: highlights a host element on pointer hover
@Directive({
  selector: '[appRowHighlight]',
  standalone: true,
})
export class RowHighlightDirective {
  private readonly el = inject(ElementRef<HTMLElement>);

  @Input() appRowHighlight = '#eff6ff';
  @Input() defaultBg = 'transparent';

  @HostListener('mouseenter')
  onMouseEnter(): void {
    this.applyBackground(this.appRowHighlight);
  }

  @HostListener('mouseleave')
  onMouseLeave(): void {
    this.applyBackground(this.defaultBg);
  }

  private applyBackground(color: string): void {
    this.el.nativeElement.style.backgroundColor = color;
  }
}

// 2. CUSTOM STRUCTURAL DIRECTIVE: renders a template only when condition is false
@Directive({
  selector: '[appUnless]',
  standalone: true,
})
export class UnlessDirective {
  private readonly templateRef = inject(TemplateRef<unknown>);
  private readonly viewContainer = inject(ViewContainerRef);
  private hasView = false;

  @Input() set appUnless(condition: boolean) {
    if (!condition && !this.hasView) {
      this.viewContainer.createEmbeddedView(this.templateRef);
      this.hasView = true;
    } else if (condition && this.hasView) {
      this.viewContainer.clear();
      this.hasView = false;
    }
  }
}

// 3. DEMO COMPONENT: combines ngClass, ngStyle, *ngIf, *ngFor, and custom directives
@Component({
  selector: 'app-directives-demo',
  standalone: true,
  imports: [CommonModule, RowHighlightDirective, UnlessDirective],
  template: `
    <section class="panel">
      <h2>Semester Progress &amp; Directives Demo</h2>

      <button type="button" (click)="toggleCompact()">
        Switch to {{ isCompact ? 'Comfortable' : 'Compact' }} View
      </button>

      <button type="button" (click)="toggleLock()">
        {{ isLocked ? 'Unlock List' : 'Lock List' }}
      </button>

      <!-- Custom structural directive (*appUnless) -->
      <p *appUnless="isLocked" class="hint">
        Hover any row below to preview the custom attribute directive.
      </p>

      <!-- Classic structural directives (*ngIf / *ngFor) -->
      <ul *ngIf="records.length > 0" class="record-list">
        <li
          *ngFor="let rec of records; trackBy: trackByRecordId"
          [appRowHighlight]="'#dbeafe'"
          [ngClass]="{
            'row-item': true,
            'row-compact': isCompact,
            'row-urgent': rec.isUrgent
          }"
          [ngStyle]="{
            'border-left-color': rec.marks >= 75 ? '#16a34a' : rec.marks >= 50 ? '#d97706' : '#dc2626',
            'font-weight': rec.isUrgent ? '600' : '400'
          }"
        >
          <span>{{ rec.subject }}</span>
          <span>{{ rec.marks }}%</span>
        </li>
      </ul>
    </section>
  `,
  styles: [
    `
      .panel {
        max-width: 560px;
      }
      .hint {
        color: #475569;
        font-size: 0.9rem;
      }
      .record-list {
        list-style: none;
        padding: 0;
        display: grid;
        gap: 0.5rem;
      }
      .row-item {
        display: flex;
        justify-content: space-between;
        padding: 0.9rem 1rem;
        border: 1px solid #e2e8f0;
        border-left-width: 5px;
        border-radius: 6px;
        transition: background-color 120ms ease;
      }
      .row-compact {
        padding: 0.45rem 0.75rem;
        font-size: 0.9rem;
      }
      .row-urgent {
        color: #991b1b;
      }
    `,
  ],
})
export class DirectivesDemoComponent {
  isCompact = false;
  isLocked = false;

  readonly records: GradeRecord[] = [
    { id: 1, subject: 'HTML & Semantic Markup', marks: 91, isUrgent: false },
    { id: 2, subject: 'CSS Grid Assignment', marks: 68, isUrgent: false },
    { id: 3, subject: 'Vitest Unit Testing Lab', marks: 44, isUrgent: true },
  ];

  toggleCompact(): void {
    this.isCompact = !this.isCompact;
  }

  toggleLock(): void {
    this.isLocked = !this.isLocked;
  }

  trackByRecordId(_index: number, record: GradeRecord): number {
    return record.id;
  }
}
