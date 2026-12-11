export interface CodelabCommentResponse {
  id: number;
  codelabId: number;
  enrollmentId: number;
  studentName: string;
  authorId: number;
  authorName: string;
  writtenByStudent: boolean;
  content: string;
  createdAt: string;
  updatedAt: string | null;
  read: boolean;
}
