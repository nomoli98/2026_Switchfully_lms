import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { CodelabsService } from './codelabs.service';

describe('CodelabsService', () => {
  let service: CodelabsService;
  let http: HttpTestingController;

  const helloWorld = {
    id: 7,
    name: 'Hello world',
    position: 1,
    subModuleId: 3,
    subModuleName: 'Variables',
    learningModuleId: 5,
    learningModuleName: 'Java Fundamentals',
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CodelabsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  describe('createCodelab', () => {
    it('POSTs the request to /codelabs and returns the created codelab', () => {
      let result: unknown;
      service
        .createCodelab({ name: 'Hello world', subModuleId: 3 })
        .subscribe((codelab) => (result = codelab));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ name: 'Hello world', subModuleId: 3 });
      req.flush(helloWorld);

      expect(result).toEqual(helloWorld);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .createCodelab({ name: 'Hello world', subModuleId: 999 })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/codelabs`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('getCodelabsBySubModule', () => {
    it('GETs the codelabs of the sub-module', () => {
      const summaries = [
        { id: 7, name: 'Hello world', position: 1 },
        { id: 8, name: 'FizzBuzz', position: 2 },
      ];
      let result: unknown;
      service.getCodelabsBySubModule(3).subscribe((codelabs) => (result = codelabs));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/submodules/3`);
      expect(req.request.method).toBe('GET');
      req.flush(summaries);

      expect(result).toEqual(summaries);
    });
  });

  describe('getCurrentCodelab', () => {
    it('GETs the codelab by its id', () => {
      let result: unknown;
      service.getCurrentCodelab(7).subscribe((codelab) => (result = codelab));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7`);
      expect(req.request.method).toBe('GET');
      req.flush(helloWorld);

      expect(result).toEqual(helloWorld);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getCurrentCodelab(404).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/codelabs/404`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('updateCodelab', () => {
    it('PUTs the new name to the codelab and returns the updated codelab', () => {
      let result: unknown;
      service.updateCodelab(7, { name: 'Hello Java' }).subscribe((codelab) => (result = codelab));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/7`);
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual({ name: 'Hello Java' });
      req.flush({ ...helloWorld, name: 'Hello Java' });

      expect(result).toEqual({ ...helloWorld, name: 'Hello Java' });
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.updateCodelab(7, { name: '' }).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/codelabs/7`)
        .flush(null, { status: 400, statusText: 'Bad Request' });

      expect(status).toBe(400);
    });
  });

  describe('assigning', () => {
    const helloWorld = { id: 7, name: 'Hello world', position: 1 };

    it('GETs the unassigned codelabs from /codelabs/available', () => {
      let result: unknown;
      service.getAvailableCodelabs().subscribe((codelabs) => (result = codelabs));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/available`);
      expect(req.request.method).toBe('GET');
      req.flush([helloWorld]);

      expect(result).toEqual([helloWorld]);
    });

    it('POSTs the codelab ids to /codelabs/submodules/{subModuleId}', () => {
      let result: unknown;
      service.assignCodelabsToSubModule(2, [7, 8]).subscribe((codelabs) => (result = codelabs));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/submodules/2`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ codelabIds: [7, 8] });
      req.flush([helloWorld]);

      expect(result).toEqual([helloWorld]);
    });

    it('DELETEs /codelabs/submodules/{subModuleId}/{codelabId} to unassign', () => {
      let done = false;
      service.unassignCodelabFromSubModule(2, 7).subscribe(() => (done = true));

      const req = http.expectOne(`${environment.BACKEND_URL}/codelabs/submodules/2/7`);
      expect(req.request.method).toBe('DELETE');
      req.flush(null);

      expect(done).toBe(true);
    });
  });
});
