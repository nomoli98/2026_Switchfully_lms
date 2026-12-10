import { Routes } from '@angular/router';

import { authGuard } from '@core/guards/auth/auth.guard';
import { coachGuard } from '@core/guards/coach/coach.guard';

export const routes: Routes = [
  {
    path: 'edit',
    canActivate: [authGuard],
    loadComponent: () => import('@pages/users/edit/edit.component').then((m) => m.EditComponent),
  },
  {
    path: 'class',
    canActivate: [authGuard],
    loadComponent: () =>
      import('@pages/users/change-class/change-class.component').then(
        (m) => m.ChangeClassComponent,
      ),
  },
  {
    path: ':userId/profile',
    canActivate: [coachGuard],
    loadComponent: () =>
      import('@pages/student-profile/student-profile.component').then(
        (m) => m.StudentProfileComponent,
      ),
  },
  {
    path: 'progress-overview',
    loadComponent: () =>
      import('@pages/dashboard/student-progress-overview/progress-overview.component').then(
        (m) => m.ProgressOverviewComponent,
      ),
  },
];
