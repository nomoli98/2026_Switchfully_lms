import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: 'module/:moduleId/new',
    loadComponent: () =>
      import('./prefilled-create/prefilled-create.component').then(
        (m) => m.PrefilledCreateComponent,
      ),
  },
  {
    path: 'listing',
    loadComponent: () => import('./overview/overview.component').then((m) => m.OverviewComponent),
  },
  {
    path: ':subModuleId/details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
  {
    path: 'all',
    loadComponent: () => import('./listing/listing.component').then((m) => m.ListingComponent),
  },
];
