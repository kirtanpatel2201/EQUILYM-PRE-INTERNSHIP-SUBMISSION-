/**
 * Topic: Angular architecture
 * Sub-topics covered: Angular application structure, components, templates, services, dependency injection
 * Reference: https://v17.angular.io/guide/architecture
 * Duration: 2 Days
 *
 * Typical Angular 17 project structure:
 *   src/
 *     app/
 *       app.config.ts          -> root providers (router, HttpClient, animations)
 *       app.routes.ts          -> route definitions
 *       app.component.ts       -> root standalone shell component
 *       features/              -> domain-specific standalone components & models
 *       core/services/         -> singleton services (@Injectable({ providedIn: 'root' }))
 *     main.ts                  -> calls bootstrapApplication(AppComponent, appConfig)
 *
 * Study notes:
 * - Angular 17 uses standalone components by default, so NgModules are optional.
 * - Keep components focused on view state and template events; delegate data work to services.
 * - Dependency Injection (DI) lets Angular create and share service instances cleanly.
 */

import { ApplicationConfig, Component, Injectable, inject } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';

// Domain model representing a CampusDesk announcement
export interface Announcement {
  id: number;
  courseCode: string;
  message: string;
  postedOn: string;
}

// 1. SERVICE LAYER: holds reusable business/data logic outside the UI component
@Injectable({
  providedIn: 'root',
})
export class AnnouncementService {
  private readonly announcements: Announcement[] = [
    {
      id: 1,
      courseCode: 'CS301',
      message: 'Bring your responsive grid layout draft to Friday lab.',
      postedOn: '2026-12-21',
    },
    {
      id: 2,
      courseCode: 'CS304',
      message: 'Vitest coverage target is 80% for service unit tests.',
      postedOn: '2026-12-20',
    },
  ];

  getRecentAnnouncements(): Announcement[] {
    return [...this.announcements];
  }

  getCountByCourse(courseCode: string): number {
    return this.announcements.filter((item) => item.courseCode === courseCode).length;
  }
}

// 2. CHILD STANDALONE COMPONENT: focused, reusable UI piece
@Component({
  selector: 'app-announcement-banner',
  standalone: true,
  template: `
    <article class="banner">
      <h3>{{ heading }}</h3>
      <ul>
        @for (item of items; track item.id) {
          <li>
            <strong>{{ item.courseCode }}:</strong> {{ item.message }}
            <small>({{ item.postedOn }})</small>
          </li>
        } @empty {
          <li>No announcements posted yet.</li>
        }
      </ul>
    </article>
  `,
  styles: [
    `
      .banner {
        border: 1px solid #dbe2ea;
        border-radius: 8px;
        padding: 1rem;
        background: #ffffff;
      }
      ul {
        margin: 0.5rem 0 0;
        padding-left: 1.25rem;
      }
      small {
        color: #64748b;
      }
    `,
  ],
})
export class AnnouncementBannerComponent {
  // 3. DEPENDENCY INJECTION: Angular supplies the root singleton instance
  private readonly announcementService = inject(AnnouncementService);

  readonly heading = 'Latest Course Notices';
  readonly items: Announcement[] = this.announcementService.getRecentAnnouncements();
}

// 4. ROOT APPLICATION SHELL: composes child components and layout template
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [AnnouncementBannerComponent],
  template: `
    <header class="app-header">
      <h1>{{ appName }}</h1>
      <p>CS301 updates: {{ cs301Count }}</p>
    </header>

    <main class="app-content">
      <app-announcement-banner />
    </main>
  `,
  styles: [
    `
      .app-header {
        padding: 1rem 1.5rem;
        background: #1e293b;
        color: #f8fafc;
      }
      .app-content {
        padding: 1.5rem;
        background: #f4f6fb;
      }
    `,
  ],
})
export class CampusDeskShellComponent {
  private readonly announcementService = inject(AnnouncementService);

  readonly appName = 'CampusDesk - Angular 17 Architecture';
  readonly cs301Count = this.announcementService.getCountByCourse('CS301');
}

// 5. APPLICATION CONFIG (in main.ts: bootstrapApplication(CampusDeskShellComponent, campusAppConfig))
export const campusAppConfig: ApplicationConfig = {
  providers: [
    provideHttpClient(),
  ],
};
