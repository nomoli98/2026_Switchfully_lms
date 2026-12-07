import { Routes } from '@angular/router';
import { HomeComponent } from '@pages/home/home.component';
import { roleRedirectGuard } from '@core/guards/role-redirect/role-redirect.guard';
import { coachGuard } from '@core/guards/coach/coach.guard';
import { authGuard } from '@core/guards/auth/auth.guard';

export const routes: Routes = [
  {
    path: '',
    component: HomeComponent,
  },
  {
    path: 'auth-redirect',
    canActivate: [roleRedirectGuard],
    children: [],
  },
  {
    path: 'dashboard',
    canActivate: [coachGuard],
    loadComponent: () =>
      import('./pages/dashboard/dashboard.component').then((m) => m.DashboardComponent),
  },
  {
    path: 'auth',
    loadChildren: () => import('./pages/auth/auth.routes').then((r) => r.routes),
  },
  {
    path: 'profile',
    canActivate: [authGuard],
    loadComponent: () =>
      import('@pages/users/profile/profile.component').then((m) => m.ProfileComponent),
  },
  {
    path: 'users',
    loadChildren: () => import('@pages/users/users.routes').then((r) => r.routes),
  },
  {
    path: 'classes',
    loadChildren: () => import('./pages/classes/classes.routes').then((r) => r.routes),
  },
  {
    path: 'courses',
    loadChildren: () => import('./pages/courses/courses.routes').then((r) => r.routes),
  },
  {
    path: 'modules',
    loadChildren: () => import('./pages/modules/modules.routes').then((r) => r.routes),
  },
  {
    path: 'sub-modules',
    loadChildren: () => import('./pages/sub-modules/sub-modules.routes').then((r) => r.routes),
  },
  {
    path: 'codelabs',
    loadChildren: () => import('./pages/codelabs/codelab.routes').then((r) => r.routes),
  },
  {
    path: 'hidden',
    loadComponent: () =>
      import('./pages/hidden/easter-egg/easter-egg.component').then((m) => m.EasterEggComponent),
  },
];
