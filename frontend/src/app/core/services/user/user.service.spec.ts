import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { environment } from '@env/environment';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { UserService } from './user.service';

describe('UserService', () => {
  let service: UserService;
  let httpTesting: HttpTestingController;

  const anna: UserResponse = { id: 1, email: 'anna@example.com', displayName: 'Anna' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(UserService);
    httpTesting = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTesting.verify());

  it('gets the current user with a GET on /users/me', () => {
    let result: UserResponse | undefined;
    service.getCurrentUser().subscribe((user) => (result = user));

    const request = httpTesting.expectOne(`${environment.BACKEND_URL}/users/me`);
    expect(request.request.method).toBe('GET');
    request.flush(anna);

    expect(result).toEqual(anna);
  });

  it('updates the display name with a PATCH on /users/me', () => {
    let result: UserResponse | undefined;
    service.updateDisplayName({ displayName: 'Anna B' }).subscribe((user) => (result = user));

    const request = httpTesting.expectOne(`${environment.BACKEND_URL}/users/me`);
    expect(request.request.method).toBe('PATCH');
    expect(request.request.body).toEqual({ displayName: 'Anna B' });
    request.flush({ ...anna, displayName: 'Anna B' });

    expect(result?.displayName).toBe('Anna B');
  });

  it('gets another user by id with a GET on /users/{id}', () => {
    let result: UserResponse | undefined;
    service.getUserById(1).subscribe((user) => (result = user));

    const request = httpTesting.expectOne(`${environment.BACKEND_URL}/users/1`);
    expect(request.request.method).toBe('GET');
    request.flush(anna);

    expect(result).toEqual(anna);
  });
});
