/**
 * Topic: Routing
 * Sub-topics covered: Route configuration, routerLink, router-outlet, parameters, guards and lazy loading
 * References:
 *   - https://v17.angular.io/guide/routing-overview
 *   - https://v17.angular.io/guide/router
 * Duration: 2 Days
 *
 * Study notes:
 * - Angular matches routes top-to-bottom, so always place the wildcard '**' route last.
 * - Use routerLink and routerLinkActive for SPA navigation without full page reloads.
 * - Functional guards (CanActivateFn) protect routes cleanly in Angular 17 using inject().
 * - Lazy loading defers loading a component/feature until the user visits that route.
 */

import { ApplicationConfig, Component, Injectable, OnInit, inject } from '@angular/core';
import {
  ActivatedRoute,
  CanActivateFn,
  Router,
  RouterLink,
  RouterLinkActive,
  RouterOutlet,
  Routes,
  provideRouter,
} from '@angular/router';

// 1. AUTH SERVICE & FUNCTIONAL ROUTE GUARD (CanActivateFn)
@Injectable({ providedIn: 'root' })
export class StudentSessionService {
  private signedIn = true;

  isLoggedIn(): boolean {
    return this.signedIn;
  }

  toggleSession(): void {
    this.signedIn = !this.signedIn;
  }
}

export const studentAuthGuard: CanActivateFn = () => {
  const session = inject(StudentSessionService);
  const router = inject(Router);

  if (session.isLoggedIn()) {
    return true;
  }
  // Redirect unauthenticated users back to the home route using a UrlTree
  return router.createUrlTree(['/']);
};

// 2. ROUTE COMPONENTS (Home, Course List, Course Detail with route/query params, 404)
@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section>
      <h2>Welcome to CampusDesk</h2>
      <p>Pick a section from the navigation bar or jump straight to your courses.</p>
      <a routerLink="/courses">Open Course Directory</a>
    </section>
  `,
})
export class HomePageComponent {}

@Component({
  selector: 'app-course-list-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section>
      <h2>Courses</h2>
      <ul>
        @for (code of courseCodes; track code) {
          <li>
            <!-- Route parameter (/courses/:code) + optional query parameter (?tab=syllabus) -->
            <a [routerLink]="['/courses', code]" [queryParams]="{ tab: 'overview' }">
              View {{ code }}
            </a>
          </li>
        }
      </ul>
    </section>
  `,
})
export class CourseListPageComponent {
  readonly courseCodes = ['CS301', 'CS304', 'CS309'];
}

@Component({
  selector: 'app-course-detail-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section>
      <h2>Course Detail: {{ courseCode }}</h2>
      <p>Active Tab (query param): <strong>{{ activeTab }}</strong></p>
      <button type="button" (click)="goBackToList()">Back to Courses</button>
      <a routerLink="/courses/CS304" [queryParams]="{ tab: 'assignments' }">
        Jump to CS304 Assignments
      </a>
    </section>
  `,
})
export class CourseDetailPageComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  courseCode = '';
  activeTab = 'overview';

  ngOnInit(): void {
    // Subscribing to paramMap/queryParamMap handles same-component route transitions
    this.route.paramMap.subscribe((params) => {
      this.courseCode = params.get('code') ?? 'UNKNOWN';
    });
    this.route.queryParamMap.subscribe((queryParams) => {
      this.activeTab = queryParams.get('tab') ?? 'overview';
    });
  }

  goBackToList(): void {
    void this.router.navigate(['/courses']);
  }
}

@Component({
  selector: 'app-admin-grades-page',
  standalone: true,
  template: `
    <section>
      <h2>My Grades (Protected Route)</h2>
      <p>Only visible when studentAuthGuard returns true.</p>
    </section>
  `,
})
export class StudentGradesPageComponent {}

@Component({
  selector: 'app-not-found-page',
  standalone: true,
  imports: [RouterLink],
  template: `
    <section>
      <h2>404 - Page Not Found</h2>
      <a routerLink="/">Return Home</a>
    </section>
  `,
})
export class NotFoundPageComponent {}

// 3. ROUTE CONFIGURATION (static, parameterized, guarded, lazy-loaded, wildcard)
export const appRoutes: Routes = [
  { path: '', component: HomePageComponent, pathMatch: 'full', title: 'CampusDesk | Home' },
  { path: 'courses', component: CourseListPageComponent, title: 'CampusDesk | Courses' },
  {
    path: 'courses/:code',
    // Lazy-loading syntax keeps this single file self-contained.
    // In a multi-file project use dynamic import:
    //   loadComponent: () => import('./course-detail-page.component').then((m) => m.CourseDetailPageComponent)
    loadComponent: () => Promise.resolve(CourseDetailPageComponent),
    title: 'CampusDesk | Course Detail',
  },
  {
    path: 'grades',
    component: StudentGradesPageComponent,
    canActivate: [studentAuthGuard],
    title: 'CampusDesk | Grades',
  },
  { path: 'home', redirectTo: '', pathMatch: 'full' },
  { path: '**', component: NotFoundPageComponent, title: 'CampusDesk | Not Found' },
];

// 4. SHELL COMPONENT WITH routerLink, routerLinkActive, AND router-outlet
@Component({
  selector: 'app-routing-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <nav class="nav-bar" aria-label="App Navigation">
      <a routerLink="/" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
        Home
      </a>
      <a routerLink="/courses" routerLinkActive="active">Courses</a>
      <a routerLink="/grades" routerLinkActive="active">Grades</a>
      <button type="button" (click)="session.toggleSession()">
        {{ session.isLoggedIn() ? 'Sign Out' : 'Sign In' }}
      </button>
    </nav>

    <main class="view-area">
      <!-- Matched route component renders here -->
      <router-outlet />
    </main>
  `,
  styles: [
    `
      .nav-bar {
        display: flex;
        gap: 1rem;
        align-items: center;
        padding: 0.75rem 1rem;
        border-bottom: 1px solid #cbd5e1;
      }
      .active {
        font-weight: 700;
        color: #1d4ed8;
        text-decoration: underline;
      }
      .view-area {
        padding: 1rem;
      }
    `,
  ],
})
export class RoutingShellComponent {
  readonly session = inject(StudentSessionService);
}

// 5. Router provider registration for main.ts / app.config.ts
export const routingAppConfig: ApplicationConfig = {
  providers: [provideRouter(appRoutes)],
};
