import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: ':classId/details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
  {
    path: 'all',
    loadComponent: () => import('./listing/listing.component').then((m) => m.ListingComponent),
  },
];
