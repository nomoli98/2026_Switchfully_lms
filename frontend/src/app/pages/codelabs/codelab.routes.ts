import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: 'new',
    loadComponent: () => import('./create/create.component').then((m) => m.CreateComponent),
  },
  {
    path: 'sub-module/:subModuleId/new',
    loadComponent: () =>
      import('./prefilled-create/prefilled-create.component').then(
        (m) => m.PrefilledCreateComponent,
      ),
  },
  {
    path: ':codelabId/details',
    loadComponent: () => import('./details/details.component').then((m) => m.DetailsComponent),
  },
  {
    path: ':codelabId/edit',
    loadComponent: () => import('./edit/edit.component').then((m) => m.EditComponent),
  },
];
