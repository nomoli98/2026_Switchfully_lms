import { inject, Service } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '@env/environment';
import { CreateCourseRequest } from '@core/dtos/requests/courses/create-course.request';
import { CourseResponse } from '@core/dtos/responses/courses/course.response';
import { CourseSummaryResponse } from '@core/dtos/responses/courses/course-summary.response';
import { UpdateCourseNameRequest } from '@core/dtos/requests/courses/update-course-name.request';
import { AssignCoursesRequest } from '@core/dtos/requests/courses/assign-courses.request';

@Service()
export class CoursesService {
  private readonly _http = inject(HttpClient);

  public createCourse(request: CreateCourseRequest): Observable<CourseResponse> {
    return this._http.post<CourseResponse>(`${environment.BACKEND_URL}/courses`, request);
  }

  public getCoursesByClass(id: number): Observable<CourseSummaryResponse[]> {
    return this._http.get<CourseSummaryResponse[]>(
      `${environment.BACKEND_URL}/class/${id}/courses`,
    );
  }

  /** Courses that are not linked to this class yet. */
  public getAvailableCoursesForClass(classId: number): Observable<CourseSummaryResponse[]> {
    return this._http.get<CourseSummaryResponse[]>(
      `${environment.BACKEND_URL}/class/${classId}/available-courses`,
    );
  }

  /** Links several existing courses to a class in one call (all or nothing). */
  public assignCoursesToClass(classId: number, request: AssignCoursesRequest): Observable<void> {
    return this._http.post<void>(`${environment.BACKEND_URL}/class/${classId}/courses`, request);
  }

  public getCurrentCourse(id: number): Observable<CourseResponse> {
    return this._http.get<CourseResponse>(`${environment.BACKEND_URL}/courses/${id}`);
  }

  public updateCourseName(
    id: number,
    request: UpdateCourseNameRequest,
  ): Observable<CourseResponse> {
    return this._http.put<CourseResponse>(`${environment.BACKEND_URL}/courses/${id}`, request);
  }

  /** Every course, by name, with its module count. */
  public getAllCourses(): Observable<CourseSummaryResponse[]> {
    return this._http.get<CourseSummaryResponse[]>(`${environment.BACKEND_URL}/courses/all`);
  }

  /** Unlinks a course from a class. The course itself is kept. */
  public removeCourseFromClass(classId: number, courseId: number): Observable<void> {
    return this._http.delete<void>(
      `${environment.BACKEND_URL}/class/${classId}/course/${courseId}`,
    );
  }
}
