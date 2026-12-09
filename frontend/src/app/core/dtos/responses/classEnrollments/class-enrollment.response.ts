import { ClassResponse } from '@core/dtos/responses/classes/class.response';

export interface ClassEnrollmentResponse {
  id: number;
  studentId: number;
  schoolClass: ClassResponse;
  joinedAt: string;
  leftAt: string | null;
}
