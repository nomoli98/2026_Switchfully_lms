import { Routes } from '@angular/router';

import { authGuard } from '@core/guards/auth/auth.guard';

export const routes: Routes = [
  {
    path: 'display',
    canActivate: [authGuard],
    loadComponent: () => import('./display/display.component').then((m) => m.DisplayComponent),
  },
  {
    path: 'edit',
    canActivate: [authGuard],
    loadComponent: () => import('@pages/users/edit/edit.component').then((m) => m.EditComponent),
  },
  {
    path: 'progress-overview',
    loadComponent: () =>
      import('./progress-overview/progress-overview.component').then(
        (m) => m.ProgressOverviewComponent,
      ),
  },
];
