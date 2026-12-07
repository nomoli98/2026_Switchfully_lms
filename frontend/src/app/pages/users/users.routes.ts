import { Routes } from '@angular/router';

import { authGuard } from '@core/guards/auth/auth.guard';

export const routes: Routes = [
  {
    path: 'edit',
    canActivate: [authGuard],
    loadComponent: () => import('@pages/users/edit/edit.component').then((m) => m.EditComponent),
  },
  {
    path: 'progress-overview',
    loadComponent: () =>
      import('@pages/dashboard/student-progress-overview/progress-overview.component').then(
        (m) => m.ProgressOverviewComponent,
      ),
  },
];
