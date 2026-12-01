import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { UserResponse } from '@core/dtos/responses/user.response';
import { UpdateDisplayNameRequest } from '@core/dtos/requests/update-display-name.request';


@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);

  getCurrentUser(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${environment.BACKEND_URL}/users/me`);
  }

  updateDisplayName(request: UpdateDisplayNameRequest): Observable<UserResponse> {
    return this.http.patch<UserResponse>(`${environment.BACKEND_URL}/users/me`, request);
  }
}
