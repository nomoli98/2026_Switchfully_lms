import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { StudentProfilesService } from './student-profiles.service';

describe('StudentProfilesService', () => {
  let service: StudentProfilesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(StudentProfilesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('getProfile GETs /users/{id}/profile', () => {
    service.getProfile(4).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/users/4/profile`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('getCodelabs GETs /users/{id}/sub-modules/{subModuleId}/codelabs', () => {
    service.getCodelabs(4, 7).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/users/4/sub-modules/7/codelabs`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('getMyProfile GETs /users/me/profile', () => {
    service.getMyProfile().subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/users/me/profile`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('getMyCodelabs GETs /users/me/sub-modules/{subModuleId}/codelabs', () => {
    service.getMyCodelabs(7).subscribe();

    const req = http.expectOne(`${environment.BACKEND_URL}/users/me/sub-modules/7/codelabs`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
});
