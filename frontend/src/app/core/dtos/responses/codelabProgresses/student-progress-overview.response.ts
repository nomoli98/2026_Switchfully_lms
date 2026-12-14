interface ProgressCount {
  id: number;
  name: string;
  done: number;
  total: number;
  percentage: number;
}

export type CourseProgressResponse = ProgressCount;

export interface ModuleProgressResponse extends ProgressCount {
  courseId: number;
}

export interface SubModuleProgressResponse extends ProgressCount {
  moduleId: number;
}

/**
 * A module that is in two courses is listed once per course (with each courseId),
 * its submodules only once. Filter `modules` by courseId and `subModules` by moduleId.
 */
export interface StudentProgressOverviewResponse {
  studentId: number;
  classId: number;
  done: number;
  total: number;
  percentage: number;
  courses: CourseProgressResponse[];
  modules: ModuleProgressResponse[];
  subModules: SubModuleProgressResponse[];
}
