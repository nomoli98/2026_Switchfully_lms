export interface StudentProgressResponse {
  studentId: number;
  displayName: string;
  doneCount: number;
  totalCount: number;
}

export interface ClassProgressResponse {
  classId: number;
  className: string;
  students: StudentProgressResponse[];
}
