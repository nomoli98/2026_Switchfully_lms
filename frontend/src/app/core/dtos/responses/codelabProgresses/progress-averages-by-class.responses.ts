export interface ProgressAveragesByStudentResponses {
  classId: number;
  className: string;
  averagePercentage: number;
  students: ProgressAveragesByStudentResponses[];
}
