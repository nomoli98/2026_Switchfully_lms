import { Routes } from '@angular/router';
import { HomeComponent } from '@pages/static/home/home.component';

export const routes: Routes = [
  {
    path:'',
    component: HomeComponent
  },
  {
    path: 'hidden',
    loadComponent: () =>
      import('./pages/hidden/easter-egg/easter-egg.component').then((m) => m.EasterEggComponent),
  },
];
