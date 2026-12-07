import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { CoursesService } from './courses.service';

describe('CoursesService', () => {
  let service: CoursesService;
  let http: HttpTestingController;

  const java = { id: 5, name: 'Java' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CoursesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('getCurrentCourse', () => {
    it('GETs the course by its id', () => {
      let result: unknown;
      service.getCurrentCourse(5).subscribe((course) => (result = course));

      const req = http.expectOne(`${environment.BACKEND_URL}/courses/5`);
      expect(req.request.method).toBe('GET');
      req.flush(java);

      expect(result).toEqual(java);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getCurrentCourse(404).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/courses/404`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('updateCourseName', () => {
    it('PUTs the new name to the course and returns the updated course', () => {
      let result: unknown;
      service
        .updateCourseName(5, { name: 'Java Advanced' })
        .subscribe((course) => (result = course));

      const req = http.expectOne(`${environment.BACKEND_URL}/courses/5`);
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual({ name: 'Java Advanced' });
      req.flush({ id: 5, name: 'Java Advanced' });

      expect(result).toEqual({ id: 5, name: 'Java Advanced' });
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .updateCourseName(5, { name: '' })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/courses/5`)
        .flush(null, { status: 400, statusText: 'Bad Request' });

      expect(status).toBe(400);
    });
  });
});
