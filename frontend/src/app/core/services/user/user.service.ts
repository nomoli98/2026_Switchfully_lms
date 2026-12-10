import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { UserResponse } from '@core/dtos/responses/users/user.response';
import { UpdateDisplayNameRequest } from '@core/dtos/requests/users/update-display-name.request';

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly _http = inject(HttpClient);

  getCurrentUser(): Observable<UserResponse> {
    return this._http.get<UserResponse>(`${environment.BACKEND_URL}/users/me`);
  }

  getUserById(id: number): Observable<UserResponse> {
    return this._http.get<UserResponse>(`${environment.BACKEND_URL}/users/${id}`);
  }

  updateDisplayName(request: UpdateDisplayNameRequest): Observable<UserResponse> {
    return this._http.patch<UserResponse>(`${environment.BACKEND_URL}/users/me`, request);
  }
}
