import { Routes } from '@angular/router';
import { studentGuard } from '@core/guards/student/student.guard';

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
    path: 'mine',
    canActivate: [studentGuard],
    loadComponent: () =>
      import('./my-classes/my-classes.component').then((m) => m.MyClassesComponent),
  },
  {
    path: 'all',
    loadComponent: () => import('./listing/listing.component').then((m) => m.ListingComponent),
  },
];
