import { UserResponse } from '@core/dtos/responses/users/user.response';
import { CourseResponse } from '@core/dtos/responses/courses/course.response';

export interface ClassResponse {
  id: number;
  name: string;
  startDate: string;
  endDate: string;
  coaches: UserResponse[];
  courses: CourseResponse[];
}
