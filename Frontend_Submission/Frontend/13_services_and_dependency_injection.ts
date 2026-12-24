/**
 * Topic: Services and dependency injection
 * Sub-topics covered: Reusable services, @Injectable, providers, separating API logic from components
 * Reference: https://v17.angular.io/guide/dependency-injection
 * Duration: 2 Days
 *
 * Study notes:
 * - providedIn: 'root' registers a tree-shakable singleton shared across the whole app.
 * - Component-level `providers: [...]` creates a fresh instance scoped to that component subtree.
 * - InjectionToken lets you inject configuration values or interfaces safely without class tokens.
 * - Keeping API/state logic inside services keeps components small, readable, and easy to test.
 */

import { Component, Injectable, InjectionToken, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { BehaviorSubject, Observable, of } from 'rxjs';
import { delay } from 'rxjs/operators';

// 1. INJECTION TOKEN FOR ENVIRONMENT / APP CONFIGURATION
export interface CampusApiConfig {
  baseUrl: string;
  requestTimeoutMs: number;
}

export const CAMPUS_API_CONFIG = new InjectionToken<CampusApiConfig>('CAMPUS_API_CONFIG', {
  providedIn: 'root',
  factory: () => ({
    baseUrl: 'https://api.campusdesk.local/v1',
    requestTimeoutMs: 5000,
  }),
});

export interface CourseResource {
  id: number;
  courseCode: string;
  title: string;
  url: string;
}

// 2. ROOT SINGLETON DATA SERVICE: separates API/state logic from UI components
@Injectable({
  providedIn: 'root',
})
export class CourseResourceService {
  private readonly apiConfig = inject(CAMPUS_API_CONFIG);

  private readonly resourcesSubject = new BehaviorSubject<CourseResource[]>([
    {
      id: 1,
      courseCode: 'CS301',
      title: 'MDN HTML Guide',
      url: 'https://developer.mozilla.org/en-US/docs/Web/HTML',
    },
    {
      id: 2,
      courseCode: 'CS301',
      title: 'Angular 17 Dependency Injection',
      url: 'https://v17.angular.io/guide/dependency-injection',
    },
  ]);

  // Expose read-only observable so components cannot call .next() directly
  readonly resources$: Observable<CourseResource[]> = this.resourcesSubject.asObservable();

  fetchResources(): Observable<CourseResource[]> {
    // Uses injected config token (swap with HttpClient.get(`${this.apiConfig.baseUrl}/resources`) in real app)
    console.log(`Fetching from ${this.apiConfig.baseUrl} (timeout: ${this.apiConfig.requestTimeoutMs}ms)`);
    return of(this.resourcesSubject.getValue()).pipe(delay(200));
  }

  addResource(courseCode: string, title: string, url: string): void {
    const current = this.resourcesSubject.getValue();
    const nextId = current.length > 0 ? Math.max(...current.map((r) => r.id)) + 1 : 1;
    this.resourcesSubject.next([...current, { id: nextId, courseCode, title, url }]);
  }
}

// 3. COMPONENT-SCOPED SERVICE: provided per component instance instead of root
@Injectable()
export class LocalFilterStateService {
  private activeCourseCode = 'ALL';

  getFilter(): string {
    return this.activeCourseCode;
  }

  setFilter(code: string): void {
    this.activeCourseCode = code;
  }
}

// 4. THIN UI COMPONENT: delegates data management to injected services
@Component({
  selector: 'app-course-resources',
  standalone: true,
  imports: [CommonModule],
  // LocalFilterStateService is scoped exclusively to this component and its children
  providers: [LocalFilterStateService],
  template: `
    <section class="resources-panel">
      <h2>Saved Study Resources</h2>

      <div class="filter-row">
        <button type="button" (click)="changeFilter('ALL')">All</button>
        <button type="button" (click)="changeFilter('CS301')">CS301</button>
        <button type="button" (click)="addSampleResource()">Add RxJS Docs</button>
      </div>

      <p>Active filter (component-scoped service): <strong>{{ filterState.getFilter() }}</strong></p>

      @if (resources$ | async; as resources) {
        <ul>
          @for (item of filterResources(resources); track item.id) {
            <li>
              <strong>{{ item.courseCode }}:</strong>
              <a [href]="item.url" target="_blank" rel="noopener noreferrer">{{ item.title }}</a>
            </li>
          } @empty {
            <li>No matching resources found.</li>
          }
        </ul>
      }
    </section>
  `,
})
export class CourseResourcesComponent {
  // Root singleton service (shared across the entire app)
  private readonly resourceService = inject(CourseResourceService);
  // Component-scoped service (fresh instance per component)
  readonly filterState = inject(LocalFilterStateService);

  readonly resources$ = this.resourceService.resources$;

  changeFilter(code: string): void {
    this.filterState.setFilter(code);
  }

  filterResources(resources: CourseResource[]): CourseResource[] {
    const filter = this.filterState.getFilter();
    if (filter === 'ALL') {
      return resources;
    }
    return resources.filter((item) => item.courseCode === filter);
  }

  addSampleResource(): void {
    this.resourceService.addResource('CS301', 'RxJS Overview', 'https://rxjs.dev/guide/overview');
  }
}
