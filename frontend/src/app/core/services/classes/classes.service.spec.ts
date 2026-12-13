import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { ClassOverviewResponse } from '@core/dtos/responses/classes/class-overview.response';
import { ClassesService } from './classes.service';
import { AssignableCoachResponse } from '@core/dtos/responses/classes/assignable-coach.response';

describe('ClassesService', () => {
  let service: ClassesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ClassesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('gets the overview of a class, with its coaches and students', () => {
    const overview: ClassOverviewResponse = {
      id: 7,
      name: 'Java 2026',
      startDate: '2026-01-05',
      endDate: '2026-06-30',
      coaches: [{ id: 1, email: 'coach@lms.be', displayName: 'Coach Carl' }],
      students: [{ id: 2, email: 'anna@lms.be', displayName: 'Anna' }],
    };
    let result: ClassOverviewResponse | undefined;
    service.getClassOverview(7).subscribe((value) => (result = value));

    const req = http.expectOne(`${environment.BACKEND_URL}/classes/7/overview`);
    expect(req.request.method).toBe('GET');
    req.flush(overview);

    expect(result).toEqual(overview);
  });

  it('gets every class the logged-in student is part of', () => {
    let result: unknown;
    service.getMyEnrolledClasses().subscribe((value) => (result = value));

    const req = http.expectOne(`${environment.BACKEND_URL}/classes/enrolled`);
    expect(req.request.method).toBe('GET');
    req.flush([{ id: 7, name: 'Java 2026', status: 'ACTIVE' }]);

    expect(result).toEqual([{ id: 7, name: 'Java 2026', status: 'ACTIVE' }]);
  });

  // ---------- CLA-4: coaches of a class ----------

  it('gets every coach that can be assigned to a class, with whether he already is', () => {
    const coaches: AssignableCoachResponse[] = [
      { keycloakId: 'kc-carl', displayName: 'Coach Carl', email: 'carl@lms.be', assigned: true },
      { keycloakId: 'kc-dana', displayName: 'Dana', email: 'dana@lms.be', assigned: false },
    ];
    let result: AssignableCoachResponse[] | undefined;
    service.getAssignableCoaches(7).subscribe((value) => (result = value));

    const req = http.expectOne(`${environment.BACKEND_URL}/class/7/assignable-coaches`);
    expect(req.request.method).toBe('GET');
    req.flush(coaches);

    expect(result).toEqual(coaches);
  });

  it('assigns coaches to a class by their Keycloak ids', () => {
    let done = false;
    service.assignCoaches(7, { keycloakIds: ['kc-dana', 'kc-eve'] }).subscribe(() => (done = true));

    const req = http.expectOne(`${environment.BACKEND_URL}/class/7/coaches`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ keycloakIds: ['kc-dana', 'kc-eve'] });
    req.flush(null);

    expect(done).toBe(true);
  });

  it('removes a coach from a class by his user id', () => {
    let done = false;
    service.removeCoach(7, 4).subscribe(() => (done = true));

    const req = http.expectOne(`${environment.BACKEND_URL}/class/7/coach/4`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);

    expect(done).toBe(true);
  });
});
