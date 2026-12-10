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

  describe('getCoursesByClass', () => {
    const summaries = [{ id: 1, name: 'Java', moduleCount: 4 }];

    it('GETs the courses of the class from /class/{classId}/courses', () => {
      let result: unknown;
      service.getCoursesByClass(3).subscribe((courses) => (result = courses));

      const req = http.expectOne(`${environment.BACKEND_URL}/class/3/courses`);
      expect(req.request.method).toBe('GET');
      req.flush(summaries);

      expect(result).toEqual(summaries);
    });
  });

  describe('getAvailableCoursesForClass', () => {
    it('GETs the courses not linked to the class yet', () => {
      let result: unknown;
      service.getAvailableCoursesForClass(3).subscribe((courses) => (result = courses));

      const req = http.expectOne(`${environment.BACKEND_URL}/class/3/available-courses`);
      expect(req.request.method).toBe('GET');
      req.flush([java]);

      expect(result).toEqual([java]);
    });
  });

  describe('assignCoursesToClass', () => {
    it('POSTs the course ids to /class/{classId}/courses', () => {
      let done = false;
      service.assignCoursesToClass(3, { courseIds: [5, 6] }).subscribe(() => (done = true));

      const req = http.expectOne(`${environment.BACKEND_URL}/class/3/courses`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ courseIds: [5, 6] });
      req.flush(null);

      expect(done).toBe(true);
    });
  });

  describe('removeCourseFromClass', () => {
    it('DELETEs the link between the class and the course', () => {
      let done = false;
      service.removeCourseFromClass(3, 5).subscribe(() => (done = true));

      const req = http.expectOne(`${environment.BACKEND_URL}/class/3/course/5`);
      expect(req.request.method).toBe('DELETE');
      req.flush(null);

      expect(done).toBe(true);
    });
  });

  describe('getAllCourses', () => {
    it('GETs every course from /courses', () => {
      let result: unknown;
      service.getAllCourses().subscribe((courses) => (result = courses));

      const req = http.expectOne(`${environment.BACKEND_URL}/courses/all`);
      expect(req.request.method).toBe('GET');
      req.flush([{ id: 5, name: 'Java', moduleCount: 2 }]);

      expect(result).toEqual([{ id: 5, name: 'Java', moduleCount: 2 }]);
    });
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
