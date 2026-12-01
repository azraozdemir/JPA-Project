/** DTOs wie im Backend (at.htl.workloads.course.SessionDto, at.htl.workloads.enrollment). */
export interface SessionDto {
  id: number;
  courseId: number;
  courseName: string;
  trainerId: number;
  trainerName: string;
  roomId: number;
  roomName: string;
  startTime: string;
  endTime: string;
  maxParticipants: number;
  enrolledCount: number;
  freeSlots: number;
}

export interface MemberDto {
  id: number;
  firstName: string;
  lastName: string;
  memberNumber: string;
}

export interface MemberEnrollmentDto {
  sessionId: number;
  courseName: string;
  trainerName: string;
  roomName: string;
  startTime: string;
  endTime: string;
  enrolledAt: string;
}

export interface EnrollmentDto {
  sessionId: number;
  memberId: number;
  courseName: string;
  startTime: string;
  enrolledAt: string;
}
