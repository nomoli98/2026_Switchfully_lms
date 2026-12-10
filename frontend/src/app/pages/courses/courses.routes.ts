import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: 'listing',
    loadComponent: () => import('./overview/overview.component').then((m) => m.OverviewComponent),
  },
  {
    path: ':courseId/details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
  {
    path: 'class/:classId/new',
    loadComponent: () =>
      import('./prefilled-create/prefilled-create.component').then(
        (m) => m.PrefilledCreateComponent,
      ),
  },
  {
    path: 'all',
    loadComponent: () => import('./listing/listing.component').then((m) => m.ListingComponent),
  },
];
