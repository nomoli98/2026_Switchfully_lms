import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: 'edit',
    loadComponent: () => import('./edit/edit.component').then((m) => m.EditComponent),
  },
  {
    path: 'listing',
    loadComponent: () => import('./listing/listing.component').then((m) => m.ListingComponent),
  },
  {
    path: '{:courseId}/details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
];
