import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'display',
    loadComponent: () => import('./display/display.component').then(m => m.DisplayComponent)
  },
];
