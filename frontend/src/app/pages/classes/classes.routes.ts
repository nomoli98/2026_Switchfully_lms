import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./form/form.component').then((m) => m.FormComponent),
  },
];
