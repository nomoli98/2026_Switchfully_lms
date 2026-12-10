import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { SubModulesService } from './sub-modules.service';

describe('SubModulesService', () => {
  let service: SubModulesService;
  let http: HttpTestingController;

  const variables = { id: 3, name: 'Variables', position: 1 };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(SubModulesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  describe('createSubModule', () => {
    it('POSTs the request to /submodules and returns the created sub-module', () => {
      let result: unknown;
      service
        .createSubModule({ name: 'Variables', learningModuleId: 5 })
        .subscribe((subModule) => (result = subModule));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ name: 'Variables', learningModuleId: 5 });
      req.flush(variables);

      expect(result).toEqual(variables);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .createSubModule({ name: 'Variables', learningModuleId: 999 })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/submodules`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('getSubModulesByModule', () => {
    it('GETs the sub-modules of the module', () => {
      const summaries = [
        { id: 3, name: 'Variables', codelabCount: 2, position: 1 },
        { id: 4, name: 'Loops', codelabCount: 0, position: 2 },
      ];
      let result: unknown;
      service.getSubModulesByModule(5).subscribe((subModules) => (result = subModules));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/modules/5`);
      expect(req.request.method).toBe('GET');
      req.flush(summaries);

      expect(result).toEqual(summaries);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getSubModulesByModule(5).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/submodules/modules/5`)
        .flush(null, { status: 403, statusText: 'Forbidden' });

      expect(status).toBe(403);
    });
  });

  describe('getCurrentSubModule', () => {
    it('GETs the sub-module by its id', () => {
      let result: unknown;
      service.getCurrentSubModule(3).subscribe((subModule) => (result = subModule));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/3`);
      expect(req.request.method).toBe('GET');
      req.flush(variables);

      expect(result).toEqual(variables);
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service.getCurrentSubModule(404).subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/submodules/404`)
        .flush(null, { status: 404, statusText: 'Not Found' });

      expect(status).toBe(404);
    });
  });

  describe('updateSubModuleName', () => {
    it('PUTs the new name to the sub-module and returns the updated sub-module', () => {
      let result: unknown;
      service
        .updateSubModuleName(3, { name: 'Constants' })
        .subscribe((subModule) => (result = subModule));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/3`);
      expect(req.request.method).toBe('PUT');
      expect(req.request.body).toEqual({ name: 'Constants' });
      req.flush({ ...variables, name: 'Constants' });

      expect(result).toEqual({ ...variables, name: 'Constants' });
    });

    it('passes a backend error on to the subscriber', () => {
      let status: number | undefined;
      service
        .updateSubModuleName(3, { name: '' })
        .subscribe({ error: (err) => (status = err.status) });

      http
        .expectOne(`${environment.BACKEND_URL}/submodules/3`)
        .flush(null, { status: 400, statusText: 'Bad Request' });

      expect(status).toBe(400);
    });
  });

  describe('assigning', () => {
    const basics = { id: 1, name: 'Basics', codelabCount: 0, position: 1 };

    it('GETs the unassigned sub-modules from /submodules/available', () => {
      let result: unknown;
      service.getAvailableSubModules().subscribe((subModules) => (result = subModules));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/available`);
      expect(req.request.method).toBe('GET');
      req.flush([basics]);

      expect(result).toEqual([basics]);
    });

    it('POSTs the sub-module ids to /submodules/modules/{moduleId}', () => {
      let result: unknown;
      service.assignSubModulesToModule(4, [1, 2]).subscribe((subModules) => (result = subModules));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/modules/4`);
      expect(req.request.method).toBe('POST');
      expect(req.request.body).toEqual({ subModuleIds: [1, 2] });
      req.flush([basics]);

      expect(result).toEqual([basics]);
    });

    it('DELETEs /submodules/modules/{moduleId}/{subModuleId} to unassign', () => {
      let done = false;
      service.unassignSubModuleFromModule(4, 1).subscribe(() => (done = true));

      const req = http.expectOne(`${environment.BACKEND_URL}/submodules/modules/4/1`);
      expect(req.request.method).toBe('DELETE');
      req.flush(null);

      expect(done).toBe(true);
    });
  });
});
