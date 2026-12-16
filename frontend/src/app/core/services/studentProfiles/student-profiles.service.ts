import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '@env/environment';
import {
  StudentCodelabResponse,
  StudentProfileResponse,
} from '@core/dtos/responses/studentProfiles/student-profile.response';

@Service()
export class StudentProfilesService {
  private readonly _http = inject(HttpClient);

  public getProfile(studentId: number) {
    return this._http.get<StudentProfileResponse>(
      `${environment.BACKEND_URL}/users/${studentId.toString()}/profile`,
    );
  }

  public getCodelabs(studentId: number, subModuleId: number) {
    return this._http.get<StudentCodelabResponse[]>(
      `${environment.BACKEND_URL}/users/${studentId.toString()}/sub-modules/${subModuleId.toString()}/codelabs`,
    );
  }

  /** The profile of the logged in student. */
  public getMyProfile() {
    return this._http.get<StudentProfileResponse>(`${environment.BACKEND_URL}/users/me/profile`);
  }

  /** The codelabs of the logged in student, all with a progressId. */
  public getMyCodelabs(subModuleId: number) {
    return this._http.get<StudentCodelabResponse[]>(
      `${environment.BACKEND_URL}/users/me/sub-modules/${subModuleId.toString()}/codelabs`,
    );
  }
}
