import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'overview',
    loadComponent: () => import('./overview/overview.component').then((m) => m.OverviewComponent),
  },
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: 'edit',
    loadComponent: () => import('./edit/edit.component').then((m) => m.EditComponent),
  },
  {
    path: 'details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
];
