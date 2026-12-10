import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { ClassEnrollmentsService } from './class-enrollments.service';

describe('ClassEnrollmentsService', () => {
  let service: ClassEnrollmentsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ClassEnrollmentsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets the current enrollment of the student', () => {
    let result: unknown;
    service.getMyEnrollment().subscribe((value) => (result = value));

    const req = http.expectOne(`${environment.BACKEND_URL}/class-enrollments/me`);
    expect(req.request.method).toBe('GET');
    req.flush(null, { status: 204, statusText: 'No Content' });

    expect(result).toBeNull();
  });

  it('posts the chosen class id as a JSON body', () => {
    service.createClassEnrollment(10).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/class-enrollments`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ classId: 10 });
    req.flush({});
  });
});
