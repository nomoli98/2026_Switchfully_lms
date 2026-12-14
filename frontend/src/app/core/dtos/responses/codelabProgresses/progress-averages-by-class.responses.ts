import { ProgressAveragesByStudentResponse } from '@core/dtos/responses/codelabProgresses/progress-averages-by-student.responses';

export interface ProgressAveragesByClassResponse {
  classId: number;
  className: string;
  averagePercentage: number;
  students: ProgressAveragesByStudentResponse[];
}
