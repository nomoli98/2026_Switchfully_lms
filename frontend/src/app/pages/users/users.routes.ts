import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'display',
    loadComponent: () => import('./display/display.component').then((m) => m.DisplayComponent),
  },
  {
    path: 'edit',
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
