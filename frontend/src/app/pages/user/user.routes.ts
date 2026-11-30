import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'display',
    loadComponent: () => import('./display/display.component').then((m) => m.DisplayComponent),
  },
  {
    path: 'edit',
    loadComponent: () => import('@pages/user/edit/edit.component').then((m) => m.EditComponent),
  },
];
